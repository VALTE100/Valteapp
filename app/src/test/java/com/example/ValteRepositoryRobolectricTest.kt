package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ValteDatabase
import com.example.data.repository.LocalValteRepository
import com.example.domain.CashCalculator
import com.example.domain.DEFAULT_BRANCH_NAME
import com.example.domain.DateUtils
import com.example.domain.WorkingStateSnapshot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ValteRepositoryRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: ValteDatabase
    private lateinit var repo: LocalValteRepository
    private val testDbName = "valte_persistence_test.db"

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(testDbName)
        db = openFileDatabase(testDbName)
        repo = createRepository(db)
    }

    @After
    fun teardown() {
        if (db.isOpen) db.close()
        context.deleteDatabase(testDbName)
    }

    private fun openFileDatabase(name: String): ValteDatabase =
        Room.databaseBuilder(context, ValteDatabase::class.java, name)
            .addMigrations(ValteDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

    private fun createRepository(database: ValteDatabase): LocalValteRepository =
        LocalValteRepository(
            context = context,
            recordDao = database.dailyCashRecordDao(),
            auditDao = database.auditTrailDao(),
            workingStateDao = database.workingStateDao(),
            dailyHistoryDao = database.dailyHistoryDao()
        )

    private fun testBundleCounts(): Map<Long, Long> = mapOf(
        200_00L to 5L,
        100_00L to 3L,
        50_00L to 3L,
        10_00L to 0L,
        5_00L to 0L
    )

    private fun testPettyCounts(): Map<Long, Long> = mapOf(
        200_00L to 200L,
        100_00L to 80L,
        50_00L to 40L,
        10_00L to 0L,
        5_00L to 0L,
        1_00L to 0L,
        50L to 0L,
        25L to 0L,
        10L to 0L,
        5L to 0L,
        1L to 0L
    )

    @Test
    fun freshInstallDoesNotSeedFakeOperationalRecords() = runBlocking {
        // Zero fake history or operational cash records are silently inserted
        assertEquals(0, repo.observeDailyHistory(DEFAULT_BRANCH_NAME).first().size)
        assertEquals(0, repo.observeRecords(DEFAULT_BRANCH_NAME).first().size)
        assertEquals(0L, repo.loadWorkingState(DEFAULT_BRANCH_NAME).previousEndingBalanceMinor)

        // Default working date uses Africa/Addis_Ababa today
        assertEquals(DateUtils.todayIso(), repo.getActiveWorkingDate())
    }

    @Test
    fun workingTablePersistsAcrossAppCloseAndPhoneRestart() = runBlocking {
        val bundles = testBundleCounts() // 1,450,000
        val petty = testPettyCounts()      //    50,000
        repo.saveWorkingState(
            WorkingStateSnapshot(
                branchName = DEFAULT_BRANCH_NAME,
                bundleCounts = bundles,
                pettyCounts = petty,
                previousEndingBalanceMinor = 1_250_000_00L,
                creditMinor = 250_000_00L,
                debitMinor = 500_000_00L,
                updatedAt = 1_700_000_000_000L
            )
        )

        // Simulate app close / phone restart by closing Room DB and opening a brand-new instance
        db.close()
        val reopenedDb = openFileDatabase(testDbName)
        db = reopenedDb
        val reopenedRepo = createRepository(reopenedDb)

        val restored = reopenedRepo.loadWorkingState(DEFAULT_BRANCH_NAME)
        assertEquals(bundles, restored.bundleCounts)
        assertEquals(petty, restored.pettyCounts)
        assertEquals(1_250_000_00L, restored.previousEndingBalanceMinor)
        assertEquals(250_000_00L, restored.creditMinor)
        assertEquals(500_000_00L, restored.debitMinor)
    }

    @Test
    fun savingAndUpdatingHistoryNeverClearsWorkingTableOrAltersPriorDate() = runBlocking {
        val initialBundles = testBundleCounts()
        val initialPetty = testPettyCounts()
        repo.saveWorkingState(
            WorkingStateSnapshot(
                branchName = DEFAULT_BRANCH_NAME,
                bundleCounts = initialBundles,
                pettyCounts = initialPetty,
                previousEndingBalanceMinor = 1_250_000_00L,
                creditMinor = 250_000_00L,
                debitMinor = 500_000_00L,
                updatedAt = 100L
            )
        )

        // Save twice on 2026-12-25 -> MUST update ONE history record
        val firstSave = repo.saveDailyHistory(
            branchName = DEFAULT_BRANCH_NAME,
            businessDate = "2026-12-25",
            finalBalanceMinor = 1_400_000_00L,
            savedAt = 200L
        )
        val secondSave = repo.saveDailyHistory(
            branchName = DEFAULT_BRANCH_NAME,
            businessDate = "2026-12-25",
            finalBalanceMinor = 1_500_000_00L,
            savedAt = 300L
        )
        assertEquals(firstSave.id, secondSave.id)
        val afterDay1 = repo.observeDailyHistory(DEFAULT_BRANCH_NAME).first()
        assertEquals(1, afterDay1.size)
        assertEquals(1_500_000_00L, afterDay1[0].finalBalanceMinor)
        assertEquals(300L, afterDay1[0].savedAt)

        // Saving daily history MUST NOT clear working table
        val workingAfterSave = repo.loadWorkingState(DEFAULT_BRANCH_NAME)
        assertEquals(initialBundles, workingAfterSave.bundleCounts)
        assertEquals(initialPetty, workingAfterSave.pettyCounts)

        // Move to next working date and change working table -> yesterday's history MUST stay untouched
        repo.setActiveWorkingDate("2026-12-26")
        val nextDayBundles = initialBundles.toMutableMap().apply { this[200_00L] = 8L }
        repo.saveWorkingState(
            workingAfterSave.copy(
                bundleCounts = nextDayBundles,
                updatedAt = 400L
            )
        )
        val day1AfterEdit = repo.getDailyHistory(DEFAULT_BRANCH_NAME, "2026-12-25")
        assertNotNull(day1AfterEdit)
        assertEquals(1_500_000_00L, day1AfterEdit!!.finalBalanceMinor)

        // Save on second date -> MUST create TWO distinct history records
        repo.saveDailyHistory(
            branchName = DEFAULT_BRANCH_NAME,
            businessDate = "2026-12-26",
            finalBalanceMinor = 2_100_000_00L,
            savedAt = 500L
        )
        val twoDays = repo.observeDailyHistory(DEFAULT_BRANCH_NAME).first()
        assertEquals(2, twoDays.size)
        assertEquals("2026-12-26", twoDays[0].businessDate)
        assertEquals("2026-12-25", twoDays[1].businessDate)

        // Deleting history MUST NOT delete working table
        repo.deleteDailyHistory(DEFAULT_BRANCH_NAME, "2026-12-25")
        assertNull(repo.getDailyHistory(DEFAULT_BRANCH_NAME, "2026-12-25"))
        val workingAfterDelete = repo.loadWorkingState(DEFAULT_BRANCH_NAME)
        assertEquals(nextDayBundles, workingAfterDelete.bundleCounts)
        assertEquals(initialPetty, workingAfterDelete.pettyCounts)
    }

    @Test
    fun migration1To2PreservesExistingCountsAndDailyHistory() = runBlocking {
        val migrationDbName = "valte_migration_test.db"
        context.deleteDatabase(migrationDbName)
        val dbFile: File = context.getDatabasePath(migrationDbName)
        dbFile.parentFile?.mkdirs()

        // Create a real v1 SQLite database matching the old schema and insert 1 record
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(migrationDbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE `demo_users` (
                            `username` TEXT NOT NULL, `fullName` TEXT NOT NULL,
                            `passwordSalt` TEXT NOT NULL, `passwordHash` TEXT NOT NULL,
                            `branchName` TEXT NOT NULL, `createdAt` INTEGER NOT NULL,
                            PRIMARY KEY(`username`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE `daily_cash_records` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `branchName` TEXT NOT NULL, `businessDate` TEXT NOT NULL,
                            `previousEndingBalanceMinor` INTEGER NOT NULL,
                            `creditMinor` INTEGER NOT NULL, `debitMinor` INTEGER NOT NULL,
                            `bundleCountsCsv` TEXT NOT NULL, `pettyCountsCsv` TEXT NOT NULL,
                            `totalBundleCashMinor` INTEGER NOT NULL, `totalPettyCashMinor` INTEGER NOT NULL,
                            `physicalCashMinor` INTEGER NOT NULL, `calculatedBalanceMinor` INTEGER NOT NULL,
                            `differenceMinor` INTEGER NOT NULL, `status` TEXT NOT NULL,
                            `updatedBy` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL,
                            `finalizedAt` INTEGER
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "CREATE UNIQUE INDEX `index_daily_cash_records_branchName_businessDate` ON `daily_cash_records` (`branchName`, `businessDate`)"
                    )
                    db.execSQL(
                        """
                        CREATE TABLE `audit_trail` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `recordId` INTEGER NOT NULL, `branchName` TEXT NOT NULL,
                            `businessDate` TEXT NOT NULL, `action` TEXT NOT NULL,
                            `actorName` TEXT NOT NULL, `summary` TEXT NOT NULL,
                            `physicalCashMinor` INTEGER NOT NULL, `calculatedBalanceMinor` INTEGER NOT NULL,
                            `differenceMinor` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "CREATE INDEX `index_audit_trail_recordId` ON `audit_trail` (`recordId`)"
                    )
                    db.execSQL(
                        "CREATE INDEX `index_audit_trail_branchName_businessDate` ON `audit_trail` (`branchName`, `businessDate`)"
                    )
                    val bundleCsv = CashCalculator.encodeCounts(testBundleCounts())
                    val pettyCsv = CashCalculator.encodeCounts(testPettyCounts())
                    db.execSQL(
                        """
                        INSERT INTO `daily_cash_records` (
                            `branchName`, `businessDate`, `previousEndingBalanceMinor`,
                            `creditMinor`, `debitMinor`, `bundleCountsCsv`, `pettyCountsCsv`,
                            `totalBundleCashMinor`, `totalPettyCashMinor`, `physicalCashMinor`,
                            `calculatedBalanceMinor`, `differenceMinor`, `status`,
                            `updatedBy`, `updatedAt`, `finalizedAt`
                        ) VALUES (
                            'Main Branch', '2026-12-20', 125000000,
                            25000000, 50000000, '$bundleCsv', '$pettyCsv',
                            145000000, 5000000, 150000000,
                            150000000, 0, 'FINALIZED',
                            'Employee', 1700000000000, 1700000000000
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(
                    db: androidx.sqlite.db.SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int
                ) = Unit
            })
            .build()
        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        v1Helper.writableDatabase
        v1Helper.close()

        // Now open with Room v2 using MIGRATION_1_2 (non-destructive)
        val migratedDb = openFileDatabase(migrationDbName)
        try {
            val migratedRepo = createRepository(migratedDb)
            val working = migratedRepo.loadWorkingState(DEFAULT_BRANCH_NAME)
            assertEquals(testBundleCounts(), working.bundleCounts)
            assertEquals(testPettyCounts(), working.pettyCounts)
            assertEquals(1_250_000_00L, working.previousEndingBalanceMinor)
            assertEquals(250_000_00L, working.creditMinor)
            assertEquals(500_000_00L, working.debitMinor)

            val history = migratedRepo.getDailyHistory(DEFAULT_BRANCH_NAME, "2026-12-20")
            assertNotNull(history)
            assertEquals(1_500_000_00L, history!!.finalBalanceMinor)
            assertEquals(1_700_000_000_000L, history.savedAt)
        } finally {
            migratedDb.close()
            context.deleteDatabase(migrationDbName)
        }
    }
}
