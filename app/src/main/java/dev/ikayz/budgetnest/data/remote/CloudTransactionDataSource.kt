package dev.ikayz.budgetnest.data.remote

import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import dev.ikayz.budgetnest.data.local.TransactionEntity
import dev.ikayz.budgetnest.data.model.TransactionType
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

enum class RemoteChangeType {
    ADDED,
    MODIFIED,
    REMOVED
}

data class RemoteTransactionChange(
    val changeType: RemoteChangeType,
    val cloudId: String,
    val entity: TransactionEntity?,
    val hasPendingWrites: Boolean
)

data class RemoteSnapshotBatch(
    val changes: List<RemoteTransactionChange>,
    val isFromCache: Boolean
)

/**
 * Contract for synchronizing user profile metadata and transactions with a cloud database.
 */
interface CloudTransactionDataSource {

    /**
     * Creates or updates the user's profile document (`users/{uid}`) in the cloud.
     */
    suspend fun upsertUserProfile(uid: String, email: String, currencyCode: String)

    /**
     * Inserts or updates [transaction] in the cloud under `users/{uid}/transactions/{cloudId}`.
     */
    suspend fun upsertTransaction(uid: String, transaction: TransactionEntity)

    /**
     * Deletes the cloud transaction document identified by [cloudId] for [uid].
     */
    suspend fun deleteTransaction(uid: String, cloudId: String)

    /**
     * Streams real-time document change batches from `users/{uid}/transactions`.
     */
    fun observeRemoteChanges(uid: String): Flow<RemoteSnapshotBatch>
}

/**
 * Cloud Firestore implementation of [CloudTransactionDataSource].
 *
 * Uses two related paths per user:
 * - `users/{uid}` for profile/currency metadata
 * - `users/{uid}/transactions/{cloudId}` for transaction records
 */
class FirestoreTransactionDataSource(
    private val firestore: FirebaseFirestore = Firebase.firestore
) : CloudTransactionDataSource {

    /**
     * Upserts the `users/{uid}` profile document matching `firestore.rules` schema validation.
     */
    override suspend fun upsertUserProfile(uid: String, email: String, currencyCode: String) {
        val payload = hashMapOf(
            "email" to email.trim(),
            "currencyCode" to currencyCode.uppercase(),
            "updatedAtMillis" to System.currentTimeMillis()
        )
        firestore.collection(USERS_COLLECTION)
            .document(uid)
            .set(payload)
            .await()
    }

    /**
     * Upserts a transaction document at `users/{uid}/transactions/{cloudId}`.
     */
    override suspend fun upsertTransaction(uid: String, transaction: TransactionEntity) {
        val payload = hashMapOf(
            "title" to transaction.title,
            "amountMinorUnits" to transaction.amountMinorUnits,
            "type" to transaction.type.name,
            "categoryId" to transaction.categoryId,
            "note" to transaction.note,
            "timestampMillis" to transaction.timestampMillis,
            "updatedAtMillis" to transaction.updatedAtMillis
        )
        transactionsCollection(uid)
            .document(transaction.cloudId)
            .set(payload)
            .await()
    }

    /**
     * Deletes the transaction document at `users/{uid}/transactions/{cloudId}`.
     */
    override suspend fun deleteTransaction(uid: String, cloudId: String) {
        transactionsCollection(uid)
            .document(cloudId)
            .delete()
            .await()
    }

    /**
     * Attaches a real-time Firestore `addSnapshotListener` to `users/{uid}/transactions` and
     * emits each incremental [RemoteSnapshotBatch] until the collecting coroutine is cancelled.
     */
    override fun observeRemoteChanges(uid: String): Flow<RemoteSnapshotBatch> = callbackFlow {
        val registration = transactionsCollection(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener

                val mappedChanges = snapshot.documentChanges.mapNotNull { change ->
                    val doc = change.document
                    val changeType = when (change.type) {
                        DocumentChange.Type.ADDED -> RemoteChangeType.ADDED
                        DocumentChange.Type.MODIFIED -> RemoteChangeType.MODIFIED
                        DocumentChange.Type.REMOVED -> RemoteChangeType.REMOVED
                    }
                    val entity = if (changeType == RemoteChangeType.REMOVED) {
                        null
                    } else {
                        parseTransactionDocument(doc.id, doc.data)
                    }
                    if (changeType != RemoteChangeType.REMOVED && entity == null) {
                        null
                    } else {
                        RemoteTransactionChange(
                            changeType = changeType,
                            cloudId = doc.id,
                            entity = entity,
                            hasPendingWrites = doc.metadata.hasPendingWrites()
                        )
                    }
                }

                trySend(
                    RemoteSnapshotBatch(
                        changes = mappedChanges,
                        isFromCache = snapshot.metadata.isFromCache
                    )
                )
            }

        awaitClose { registration.remove() }
    }

    /**
     * Returns the Firestore subcollection reference `users/{uid}/transactions`.
     */
    private fun transactionsCollection(uid: String) =
        firestore.collection(USERS_COLLECTION)
            .document(uid)
            .collection(TRANSACTIONS_COLLECTION)

    /**
     * Safely maps a raw Firestore document map into a [TransactionEntity], returning `null`
     * if required fields are missing or malformed.
     */
    private fun parseTransactionDocument(
        docId: String,
        data: Map<String, Any>?
    ): TransactionEntity? {
        if (data == null) return null
        val title = (data["title"] as? String)?.trim().orEmpty()
        val amountMinorUnits = (data["amountMinorUnits"] as? Number)?.toLong() ?: return null
        val typeName = data["type"] as? String ?: return null
        val type = runCatching { TransactionType.valueOf(typeName) }.getOrNull() ?: return null
        val categoryId = (data["categoryId"] as? String)?.trim().orEmpty()
        val note = (data["note"] as? String)?.trim().orEmpty()
        val timestampMillis = (data["timestampMillis"] as? Number)?.toLong() ?: return null
        val updatedAtMillis = (data["updatedAtMillis"] as? Number)?.toLong() ?: timestampMillis

        if (title.isEmpty() || amountMinorUnits <= 0L || categoryId.isEmpty()) return null

        return TransactionEntity(
            id = 0L,
            title = title,
            amountMinorUnits = amountMinorUnits,
            type = type,
            categoryId = categoryId,
            note = note,
            timestampMillis = timestampMillis,
            cloudId = docId,
            updatedAtMillis = updatedAtMillis
        )
    }

    companion object {
        private const val USERS_COLLECTION = "users"
        private const val TRANSACTIONS_COLLECTION = "transactions"
    }
}
