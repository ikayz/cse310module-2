package dev.ikayz.budgetnest.data.repository

import dev.ikayz.budgetnest.data.local.TransactionDao
import dev.ikayz.budgetnest.data.local.TransactionEntity
import dev.ikayz.budgetnest.data.model.PredefinedCategories
import dev.ikayz.budgetnest.data.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Single source of truth for transaction data.
 *
 * Wraps [TransactionDao] to enforce basic data invariants (trimmed text, positive amounts)
 * and combine raw SQLite totals into a reactive [FinancialSummary].
 */
class TransactionRepository(
    private val transactionDao: TransactionDao
) {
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
     * Validates, trims, and inserts a new [transaction], returning its generated row ID.
     */
    suspend fun addTransaction(transaction: TransactionEntity): Long {
        val sanitized = sanitizeAndValidate(transaction)
        return transactionDao.insert(sanitized)
    }

    /**
     * Validates, trims, and updates an existing [transaction] with a positive ID.
     */
    suspend fun updateTransaction(transaction: TransactionEntity) {
        require(transaction.id > 0L) { "Cannot update a transaction without a valid ID." }
        val sanitized = sanitizeAndValidate(transaction)
        transactionDao.update(sanitized)
    }

    /**
     * Permanently deletes the given [transaction] from local storage.
     */
    suspend fun deleteTransaction(transaction: TransactionEntity) {
        transactionDao.delete(transaction)
    }

    /**
     * Permanently deletes the transaction matching [id] from local storage.
     */
    suspend fun deleteTransactionById(id: Long) {
        transactionDao.deleteById(id)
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
