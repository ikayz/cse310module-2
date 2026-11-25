package dev.ikayz.budgetnest.data.local

import androidx.room.TypeConverter
import dev.ikayz.budgetnest.data.model.TransactionType

/**
 * Converts Kotlin types that SQLite does not support natively into SQLite-compatible columns.
 */
class Converters {

    /**
     * Serializes a [TransactionType] enum constant to its name for SQLite storage.
     */
    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    /**
     * Deserializes a stored SQLite string back into its corresponding [TransactionType].
     */
    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)
}
