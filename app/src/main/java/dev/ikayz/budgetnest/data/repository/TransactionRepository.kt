package dev.ikayz.budgetnest.data.repository

import dev.ikayz.budgetnest.data.local.TransactionDao
import dev.ikayz.budgetnest.data.local.TransactionEntity
import dev.ikayz.budgetnest.data.model.PredefinedCategories
import dev.ikayz.budgetnest.data.model.TransactionType
import dev.ikayz.budgetnest.data.remote.CloudTransactionDataSource
import dev.ikayz.budgetnest.data.remote.RemoteChangeType
import dev.ikayz.budgetnest.data.remote.RemoteTransactionChange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Single source of truth for transaction data.
 *
 * Room remains the fast, offline-first local store observed by the UI. When a user is signed in
 * and a [CloudTransactionDataSource] is attached, local CRUD mutations are pushed to Cloud
 * Firestore and real-time Firestore snapshot changes are pulled back into Room.
 */
class TransactionRepository(
    private val transactionDao: TransactionDao,
    private val cloudDataSource: CloudTransactionDataSource? = null
) {
    private var activeUserId: String? = null
    private var syncJob: Job? = null

    private val _cloudChangeNotifications = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val cloudChangeNotifications: SharedFlow<String> = _cloudChangeNotifications.asSharedFlow()

    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.observeAll()

    val financialSummary: Flow<FinancialSummary> = combine(
        transactionDao.observeTotalByType(TransactionType.INCOME),
        transactionDao.observeTotalByType(TransactionType.EXPENSE)
    ) { totalIncome, totalExpense ->
        FinancialSummary(
            totalIncomeMinorUnits = totalIncome,
            totalExpenseMinorUnits = totalExpense
        )
    }

    /**
     * Starts bidirectional synchronization for the signed-in user [uid]:
     * 1. Upserts the user's profile document (`users/{uid}`).
     * 2. Pushes any local Room rows to Firestore.
     * 3. Subscribes to live Firestore snapshot changes and applies remote updates into Room.
     */
    fun startCloudSync(
        scope: CoroutineScope,
        uid: String,
        email: String,
        currencyCode: String = "ZMW"
    ) {
        val remote = cloudDataSource ?: return
        if (activeUserId == uid && syncJob?.isActive == true) return

        syncJob?.cancel()
        activeUserId = uid

        syncJob = scope.launch {
            runCatching {
                remote.upsertUserProfile(uid = uid, email = email, currencyCode = currencyCode)
                pushLocalTransactionsToCloud(uid, remote)
            }.onFailure {
                _cloudChangeNotifications.tryEmit("Cloud sync paused — working offline")
            }

            var hasReceivedInitialServerSnapshot = false

            remote.observeRemoteChanges(uid)
                .catch {
                    _cloudChangeNotifications.tryEmit("Cloud listener interrupted — retrying on reconnect")
                }
                .collect { batch ->
                    val shouldNotify = hasReceivedInitialServerSnapshot
                    for (change in batch.changes) {
                        applyRemoteChange(change, shouldNotify = shouldNotify)
                    }
                    if (!batch.isFromCache) {
                        hasReceivedInitialServerSnapshot = true
                    }
                }
        }
    }

    /**
     * Stops active cloud synchronization and clears the local Room cache on sign-out so
     * another user signing in on the same device starts cleanly.
     */
    suspend fun stopCloudSyncAndClearLocal() {
        syncJob?.cancel()
        syncJob = null
        activeUserId = null
        transactionDao.clearAll()
    }

    /**
     * Observes the [limit] most recent transactions from Room.
     */
    fun observeRecentTransactions(limit: Int = 5): Flow<List<TransactionEntity>> {
        require(limit > 0) { "Recent transaction limit must be positive." }
        return transactionDao.observeRecent(limit)
    }

    /**
     * Observes transactions filtered by optional [type] and a user-entered [searchQuery]
     * matched against title, note, and user-visible category names.
     */
    fun observeFilteredTransactions(
        type: TransactionType? = null,
        searchQuery: String = ""
    ): Flow<List<TransactionEntity>> {
        val trimmedQuery = searchQuery.trim()
        val escapedQuery = escapeLikeQuery(trimmedQuery)
        val matchingCategoryIds = if (trimmedQuery.isEmpty()) {
            emptyList()
        } else {
            PredefinedCategories.all
                .filter { it.name.contains(trimmedQuery, ignoreCase = true) }
                .map { it.id }
        }

        return transactionDao.observeFiltered(
            type = type,
            escapedQuery = escapedQuery,
            matchingCategoryIds = matchingCategoryIds
        )
    }

    /**
     * Escapes SQLite `LIKE` wildcard characters (`\`, `%`, and `_`) so user search input
     * is matched literally when paired with `ESCAPE '\'`.
     */
    internal fun escapeLikeQuery(query: String): String =
        query
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")

    /**
     * Observes a single transaction by [id], emitting `null` if it is deleted or missing.
     */
    fun observeTransactionById(id: Long): Flow<TransactionEntity?> =
        transactionDao.observeById(id)

    /**
     * Loads a single transaction once by [id], or returns `null` if not found.
     */
    suspend fun getTransactionById(id: Long): TransactionEntity? =
        transactionDao.getById(id)

    /**
     * Validates, trims, and inserts a new [transaction] into Room, then syncs it to Firestore
     * if a user is signed in.
     */
    suspend fun addTransaction(transaction: TransactionEntity): Long {
        val sanitized = sanitizeAndValidate(transaction).copy(
            updatedAtMillis = System.currentTimeMillis()
        )
        val rowId = transactionDao.insert(sanitized)
        syncUpsertToCloud(sanitized)
        return rowId
    }

    /**
     * Validates, trims, and updates an existing [transaction] in Room, then syncs the update
     * to Firestore if a user is signed in.
     */
    suspend fun updateTransaction(transaction: TransactionEntity) {
        require(transaction.id > 0L) { "Cannot update a transaction without a valid ID." }
        val sanitized = sanitizeAndValidate(transaction).copy(
            updatedAtMillis = System.currentTimeMillis()
        )
        transactionDao.update(sanitized)
        syncUpsertToCloud(sanitized)
    }

    /**
     * Permanently deletes the given [transaction] from Room and removes it from Firestore.
     */
    suspend fun deleteTransaction(transaction: TransactionEntity) {
        transactionDao.delete(transaction)
        syncDeleteToCloud(transaction.cloudId)
    }

    /**
     * Permanently deletes the transaction matching [id] from Room and removes it from Firestore.
     */
    suspend fun deleteTransactionById(id: Long) {
        val existing = transactionDao.getById(id)
        transactionDao.deleteById(id)
        if (existing != null) {
            syncDeleteToCloud(existing.cloudId)
        }
    }

    /**
     * Pushes all existing local Room transactions to Firestore for [uid].
     */
    private suspend fun pushLocalTransactionsToCloud(
        uid: String,
        remote: CloudTransactionDataSource
    ) {
        val localItems = transactionDao.getAllOnce()
        for (item in localItems) {
            remote.upsertTransaction(uid, item)
        }
    }

    /**
     * Applies a single real-time Firestore document change into Room and emits a user-facing
     * notification when the change originated remotely from the cloud.
     */
    private suspend fun applyRemoteChange(
        change: RemoteTransactionChange,
        shouldNotify: Boolean
    ) {
        when (change.changeType) {
            RemoteChangeType.ADDED, RemoteChangeType.MODIFIED -> {
                val remoteEntity = change.entity ?: return
                val localExisting = transactionDao.getByCloudId(change.cloudId)
                if (localExisting == null) {
                    transactionDao.insert(remoteEntity.copy(id = 0L))
                    if (shouldNotify && !change.hasPendingWrites) {
                        _cloudChangeNotifications.tryEmit("Cloud update: \"${remoteEntity.title}\" added")
                    }
                } else if (hasMeaningfulDifference(localExisting, remoteEntity)) {
                    transactionDao.update(remoteEntity.copy(id = localExisting.id))
                    if (shouldNotify && !change.hasPendingWrites) {
                        _cloudChangeNotifications.tryEmit("Cloud update: \"${remoteEntity.title}\" updated")
                    }
                }
            }

            RemoteChangeType.REMOVED -> {
                val localExisting = transactionDao.getByCloudId(change.cloudId)
                if (localExisting != null) {
                    transactionDao.deleteByCloudId(change.cloudId)
                    if (shouldNotify && !change.hasPendingWrites) {
                        _cloudChangeNotifications.tryEmit("Cloud update: \"${localExisting.title}\" removed")
                    }
                }
            }
        }
    }

    /**
     * Returns `true` when [remote] differs from [local] in any persisted user field.
     */
    private fun hasMeaningfulDifference(
        local: TransactionEntity,
        remote: TransactionEntity
    ): Boolean {
        return local.title != remote.title ||
            local.amountMinorUnits != remote.amountMinorUnits ||
            local.type != remote.type ||
            local.categoryId != remote.categoryId ||
            local.note != remote.note ||
            local.timestampMillis != remote.timestampMillis
    }

    /**
     * Pushes a local insert or update to Firestore when signed in, swallowing network errors
     * so offline writes still succeed locally.
     */
    private suspend fun syncUpsertToCloud(transaction: TransactionEntity) {
        val uid = activeUserId ?: return
        val remote = cloudDataSource ?: return
        runCatching { remote.upsertTransaction(uid, transaction) }
    }

    /**
     * Pushes a local deletion to Firestore when signed in, swallowing network errors
     * so offline deletes still succeed locally.
     */
    private suspend fun syncDeleteToCloud(cloudId: String) {
        val uid = activeUserId ?: return
        val remote = cloudDataSource ?: return
        runCatching { remote.deleteTransaction(uid, cloudId) }
    }

    /**
     * Trims text fields and enforces repository invariants (non-blank title, positive amount,
     * and non-blank category ID) before persisting a transaction.
     */
    private fun sanitizeAndValidate(transaction: TransactionEntity): TransactionEntity {
        val trimmedTitle = transaction.title.trim()
        val trimmedNote = transaction.note.trim()

        require(trimmedTitle.isNotEmpty()) { "Transaction title cannot be blank." }
        require(transaction.amountMinorUnits > 0L) { "Transaction amount must be greater than zero." }
        require(transaction.categoryId.isNotBlank()) { "Transaction category ID cannot be blank." }

        return transaction.copy(
            title = trimmedTitle,
            note = trimmedNote
        )
    }
}
