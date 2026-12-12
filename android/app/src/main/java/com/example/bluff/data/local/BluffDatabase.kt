package com.example.bluff.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.bluff.data.local.dao.*
import com.example.bluff.data.local.entity.*

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        AppSettingsEntity::class,
        DebtEntity::class,
        SplitBillEntity::class,
        SplitParticipantEntity::class
    ],
    version = 9,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class BluffDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun appSettingsDao(): AppSettingsDao
    abstract fun debtDao(): DebtDao
    abstract fun splitBillDao(): SplitBillDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN parentId TEXT")
                db.execSQL("ALTER TABLE categories ADD COLUMN quickAmounts TEXT DEFAULT '[]'")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS debts (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        amountMinor INTEGER NOT NULL,
                        direction TEXT NOT NULL,
                        contactName TEXT NOT NULL,
                        contactPhone TEXT,
                        note TEXT,
                        isPaid INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL,
                        paidAt INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS sync_queue")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN goalId TEXT")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE expense_cycles (
                        id TEXT PRIMARY KEY NOT NULL,
                        categoryId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        amountMinor INTEGER NOT NULL DEFAULT 0,
                        cycleDays INTEGER NOT NULL,
                        lastTransactionDate TEXT NOT NULL,
                        nextDueDate TEXT NOT NULL,
                        isActive INTEGER NOT NULL DEFAULT 1,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """)
                db.execSQL("CREATE UNIQUE INDEX index_expense_cycles_categoryId ON expense_cycles(categoryId)")
                db.execSQL("""
                    CREATE TABLE category_cycle_defaults (
                        categoryId TEXT PRIMARY KEY NOT NULL,
                        categoryName TEXT NOT NULL,
                        defaultCycleDays INTEGER NOT NULL
                    )
                """)
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN iconType TEXT NOT NULL DEFAULT 'emoji'")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS split_bills (
                        id TEXT PRIMARY KEY NOT NULL,
                        transactionId TEXT NOT NULL,
                        totalAmountMinor INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(transactionId) REFERENCES transactions(id) ON DELETE CASCADE
                    )
                """)
                db.execSQL("CREATE UNIQUE INDEX index_split_bills_transactionId ON split_bills(transactionId)")
                
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS split_participants (
                        id TEXT PRIMARY KEY NOT NULL,
                        splitBillId TEXT NOT NULL,
                        contactName TEXT NOT NULL,
                        contactPhone TEXT,
                        amountMinor INTEGER NOT NULL,
                        isPaid INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY(splitBillId) REFERENCES split_bills(id) ON DELETE CASCADE
                    )
                """)
                db.execSQL("CREATE INDEX index_split_participants_splitBillId ON split_participants(splitBillId)")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Preserve split_bills and split_participants across transactions table rebuild
                db.execSQL("CREATE TABLE split_bills_tmp AS SELECT * FROM split_bills")
                db.execSQL("CREATE TABLE split_participants_tmp AS SELECT * FROM split_participants")
                db.execSQL("DROP TABLE split_participants")
                db.execSQL("DROP TABLE split_bills")

                db.execSQL(
                    """
                    CREATE TABLE transactions_new (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        amount INTEGER NOT NULL,
                        currencyCode TEXT NOT NULL DEFAULT 'INR',
                        type TEXT NOT NULL,
                        categoryId TEXT,
                        note TEXT,
                        transactionDate TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO transactions_new (id, userId, amount, currencyCode, type, categoryId, note, transactionDate, createdAt, updatedAt)
                    SELECT id, userId, amount, currencyCode, type, categoryId, note, transactionDate, createdAt, updatedAt
                    FROM transactions
                    WHERE type != 'TRANSFER'
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE transactions")
                db.execSQL("ALTER TABLE transactions_new RENAME TO transactions")

                db.execSQL(
                    """
                    CREATE TABLE split_bills (
                        id TEXT PRIMARY KEY NOT NULL,
                        transactionId TEXT NOT NULL,
                        totalAmountMinor INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(transactionId) REFERENCES transactions(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX index_split_bills_transactionId ON split_bills(transactionId)")
                db.execSQL(
                    """
                    INSERT INTO split_bills (id, transactionId, totalAmountMinor, createdAt)
                    SELECT id, transactionId, totalAmountMinor, createdAt
                    FROM split_bills_tmp
                    WHERE transactionId IN (SELECT id FROM transactions)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE split_participants (
                        id TEXT PRIMARY KEY NOT NULL,
                        splitBillId TEXT NOT NULL,
                        contactName TEXT NOT NULL,
                        contactPhone TEXT,
                        amountMinor INTEGER NOT NULL,
                        isPaid INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY(splitBillId) REFERENCES split_bills(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX index_split_participants_splitBillId ON split_participants(splitBillId)")
                db.execSQL(
                    """
                    INSERT INTO split_participants (id, splitBillId, contactName, contactPhone, amountMinor, isPaid)
                    SELECT id, splitBillId, contactName, contactPhone, amountMinor, isPaid
                    FROM split_participants_tmp
                    WHERE splitBillId IN (SELECT id FROM split_bills)
                    """.trimIndent()
                )

                db.execSQL("DROP TABLE split_participants_tmp")
                db.execSQL("DROP TABLE split_bills_tmp")

                db.execSQL("DROP TABLE IF EXISTS accounts")
                db.execSQL("DROP TABLE IF EXISTS budgets")
                db.execSQL("DROP TABLE IF EXISTS goals")
                db.execSQL("DROP TABLE IF EXISTS recurring_transactions")
                db.execSQL("DROP TABLE IF EXISTS expense_cycles")
                db.execSQL("DROP TABLE IF EXISTS category_cycle_defaults")
                db.execSQL("DROP TABLE IF EXISTS transaction_tags")
                db.execSQL("DROP TABLE IF EXISTS tags")
            }
        }

        fun create(context: Context): BluffDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                BluffDatabase::class.java,
                "bluff_db"
            ).addMigrations(
                MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, 
                MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9
            ).build()
        }
    }
}

