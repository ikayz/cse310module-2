package dev.ikayz.budgetnest.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [TransactionEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class BudgetNestDatabase : RoomDatabase() {

    /**
     * Returns the Room DAO used to query and mutate the `transactions` table.
     */
    abstract fun transactionDao(): TransactionDao

    companion object {
        private const val DATABASE_NAME = "budgetnest.db"

        /**
         * Builds the persistent SQLite-backed [BudgetNestDatabase] using the application context.
         */
        fun create(context: Context): BudgetNestDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                BudgetNestDatabase::class.java,
                DATABASE_NAME
            ).build()
        }
    }
}
