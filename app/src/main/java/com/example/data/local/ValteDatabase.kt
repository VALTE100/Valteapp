package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserAccountEntity::class,
        DailyCashRecordEntity::class,
        AuditTrailEntity::class,
        WorkingStateEntity::class,
        DailyHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ValteDatabase : RoomDatabase() {
    abstract fun userAccountDao(): UserAccountDao
    abstract fun dailyCashRecordDao(): DailyCashRecordDao
    abstract fun auditTrailDao(): AuditTrailDao
    abstract fun workingStateDao(): WorkingStateDao
    abstract fun dailyHistoryDao(): DailyHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: ValteDatabase? = null

        /**
         * Safe non-destructive migration from v1 to v2:
         * - Creates independent working_state and daily_history tables.
         * - Preserves the most recently updated cash-counting inputs into working_state.
         * - Preserves existing daily records into daily_history (one row per date).
         * - Leaves legacy tables intact so zero user data is ever lost.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `working_state` (
                        `branchName` TEXT NOT NULL,
                        `bundleCountsCsv` TEXT NOT NULL,
                        `pettyCountsCsv` TEXT NOT NULL,
                        `previousEndingBalanceMinor` INTEGER NOT NULL,
                        `creditMinor` INTEGER NOT NULL,
                        `debitMinor` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`branchName`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `branchName` TEXT NOT NULL,
                        `businessDate` TEXT NOT NULL,
                        `finalBalanceMinor` INTEGER NOT NULL,
                        `savedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_history_branchName_businessDate`
                    ON `daily_history` (`branchName`, `businessDate`)
                    """.trimIndent()
                )

                // Copy the latest existing record per branch into working_state so no counts are lost.
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `working_state` (
                        `branchName`, `bundleCountsCsv`, `pettyCountsCsv`,
                        `previousEndingBalanceMinor`, `creditMinor`, `debitMinor`, `updatedAt`
                    )
                    SELECT r.`branchName`, r.`bundleCountsCsv`, r.`pettyCountsCsv`,
                           r.`previousEndingBalanceMinor`, r.`creditMinor`, r.`debitMinor`, r.`updatedAt`
                    FROM `daily_cash_records` r
                    INNER JOIN (
                        SELECT `branchName`, MAX(`updatedAt`) AS `maxUpdatedAt`
                        FROM `daily_cash_records`
                        GROUP BY `branchName`
                    ) latest
                    ON r.`branchName` = latest.`branchName` AND r.`updatedAt` = latest.`maxUpdatedAt`
                    """.trimIndent()
                )

                // Copy existing daily records into daily_history (one row per branch + date).
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `daily_history` (
                        `branchName`, `businessDate`, `finalBalanceMinor`, `savedAt`
                    )
                    SELECT `branchName`, `businessDate`, `calculatedBalanceMinor`, `updatedAt`
                    FROM `daily_cash_records`
                    ORDER BY `businessDate` ASC
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ValteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ValteDatabase::class.java,
                    "valte_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
