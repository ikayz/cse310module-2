package dev.ikayz.budgetnest.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import dev.ikayz.budgetnest.data.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    /**
     * Observes all stored transactions ordered from newest to oldest.
     */
    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    /**
     * Observes up to [limit] most recent transactions ordered from newest to oldest.
     */
    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<TransactionEntity>>

    /**
     * Observes transactions filtered by optional [type] and a pre-escaped [escapedQuery]
     * matched against `title`, `note`, or [matchingCategoryIds].
     */
    @Query(
        """
        SELECT * FROM transactions
        WHERE (:type IS NULL OR type = :type)
          AND (
            :escapedQuery = ''
            OR title LIKE '%' || :escapedQuery || '%' ESCAPE '\'
            OR note LIKE '%' || :escapedQuery || '%' ESCAPE '\'
            OR categoryId IN (:matchingCategoryIds)
          )
        ORDER BY timestampMillis DESC, id DESC
        """
    )
    fun observeFiltered(
        type: TransactionType?,
        escapedQuery: String,
        matchingCategoryIds: List<String>
    ): Flow<List<TransactionEntity>>

    /**
     * Observes the sum of `amountMinorUnits` for all transactions of [type], defaulting to `0L`
     * when no rows exist.
     */
    @Query("SELECT COALESCE(SUM(amountMinorUnits), 0) FROM transactions WHERE type = :type")
    fun observeTotalByType(type: TransactionType): Flow<Long>

    /**
     * Observes a single transaction by its primary key [id], emitting `null` if it does not exist.
     */
    @Query("SELECT * FROM transactions WHERE id = :id")
    fun observeById(id: Long): Flow<TransactionEntity?>

    /**
     * Performs a one-shot lookup of a transaction by its primary key [id].
     */
    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    /**
     * Inserts [transaction] into the database and returns its newly generated row ID.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity): Long

    /**
     * Updates an existing transaction row matching [transaction]'s primary key.
     */
    @Update
    suspend fun update(transaction: TransactionEntity)

    /**
     * Deletes the given [transaction] row from the database.
     */
    @Delete
    suspend fun delete(transaction: TransactionEntity)

    /**
     * Deletes the transaction row with the given primary key [id].
     */
    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    /**
     * Looks up a local transaction by its Firestore document [cloudId], or returns `null`.
     */
    @Query("SELECT * FROM transactions WHERE cloudId = :cloudId LIMIT 1")
    suspend fun getByCloudId(cloudId: String): TransactionEntity?

    /**
     * Deletes the local transaction matching Firestore document [cloudId].
     */
    @Query("DELETE FROM transactions WHERE cloudId = :cloudId")
    suspend fun deleteByCloudId(cloudId: String)

    /**
     * Returns a one-shot snapshot of all local transactions for initial cloud synchronization.
     */
    @Query("SELECT * FROM transactions")
    suspend fun getAllOnce(): List<TransactionEntity>

    /**
     * Removes all cached local transactions (used when signing out so accounts remain isolated).
     */
    @Query("DELETE FROM transactions")
    suspend fun clearAll()
}
