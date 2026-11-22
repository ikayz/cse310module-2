package dev.ikayz.budgetnest.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.ikayz.budgetnest.data.model.TransactionType

/**
 * Room table storing individual income and expense transactions.
 *
 * - [amountMinorUnits] is stored as a positive [Long] representing minor units (ngwee for ZMW).
 *   Whether it adds to or subtracts from the balance is determined by [type].
 * - [categoryId] stores a stable string key (e.g., "expense_food") so predefined categories
 *   can later coexist with user-defined categories without schema breakage.
 */
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["timestampMillis"]),
        Index(value = ["type"])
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
    val timestampMillis: Long
)
