package dev.ikayz.budgetnest.data.local

import androidx.room.TypeConverter
import dev.ikayz.budgetnest.data.model.TransactionType

/**
 * Converts Kotlin types that SQLite does not support natively into SQLite-compatible columns.
 */
class Converters {

    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)
}
