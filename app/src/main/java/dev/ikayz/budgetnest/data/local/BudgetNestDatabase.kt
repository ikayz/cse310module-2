package dev.ikayz.budgetnest.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TransactionEntity::class],
    version = 2,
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
         * Non-destructive migration from schema version 1 to 2 adding `cloudId` (unique index)
         * and `updatedAtMillis` for Cloud Firestore synchronization without losing local rows.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN cloudId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transactions ADD COLUMN updatedAtMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE transactions SET cloudId = 'local_' || id WHERE cloudId = ''")
                db.execSQL("UPDATE transactions SET updatedAtMillis = timestampMillis WHERE updatedAtMillis = 0")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_transactions_cloudId ON transactions(cloudId)"
                )
            }
        }

        /**
         * Builds the persistent SQLite-backed [BudgetNestDatabase] using the application context.
         */
        fun create(context: Context): BudgetNestDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                BudgetNestDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .build()
        }
    }
}
