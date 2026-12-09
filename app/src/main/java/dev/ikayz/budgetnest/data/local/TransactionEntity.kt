package dev.ikayz.budgetnest.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.ikayz.budgetnest.data.model.TransactionType
import java.util.UUID

/**
 * Room table storing individual income and expense transactions.
 *
 * - [amountMinorUnits] is stored as a positive [Long] representing minor units (ngwee for ZMW).
 *   Whether it adds to or subtracts from the balance is determined by [type].
 * - [categoryId] stores a stable string key (e.g., "expense_food") so predefined categories
 *   can later coexist with user-defined categories without schema breakage.
 * - [cloudId] is a unique Firestore document ID enabling idempotent Room <-> Firestore sync.
 */
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["timestampMillis"]),
        Index(value = ["type"]),
        Index(value = ["cloudId"], unique = true)
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val amountMinorUnits: Long,
    val type: TransactionType,
    val categoryId: String,
    val note: String = "",
    val timestampMillis: Long,
    val cloudId: String = UUID.randomUUID().toString(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
