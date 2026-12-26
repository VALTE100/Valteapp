package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ValteDatabase
import com.example.data.repository.LocalValteRepository
import com.example.domain.CashCalculator
import com.example.domain.DEFAULT_BRANCH_NAME
import com.example.domain.STATUS_DRAFT
import com.example.domain.STATUS_FINALIZED
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ValteRepositoryRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: ValteDatabase
    private lateinit var repo: LocalValteRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ValteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = LocalValteRepository(
            context = context,
            userDao = db.userAccountDao(),
            recordDao = db.dailyCashRecordDao(),
            auditDao = db.auditTrailDao()
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun seedDataAndDemoLoginWorkEndToEnd() = runBlocking {
        repo.ensureSeedData()
        // Calling twice must be idempotent (no duplicate seed crash)
        repo.ensureSeedData()

        val loginResult = repo.loginDemo(
            LocalValteRepository.DEMO_USERNAME,
            LocalValteRepository.DEMO_PASSWORD
        )
        assertTrue(loginResult.isSuccess)
        assertEquals("Branch Officer", loginResult.getOrNull()?.fullName)

        val records = repo.observeRecords(DEFAULT_BRANCH_NAME).first()
        assertEquals(2, records.size)

        val prevBalance = repo.getPreviousEndingBalanceMinor(
            DEFAULT_BRANCH_NAME,
            LocalValteRepository.INITIAL_WORKING_DATE
        )
        assertEquals(1_250_000_00L, prevBalance)

        val sample = repo.getRecord(DEFAULT_BRANCH_NAME, LocalValteRepository.INITIAL_WORKING_DATE)
        assertNotNull(sample)
        assertEquals(1_450_000_00L, sample!!.totalBundleCashMinor)
        assertEquals(50_000_00L, sample.totalPettyCashMinor)
        assertEquals(1_500_000_00L, sample.physicalCashMinor)
        assertEquals(1_500_000_00L, sample.calculatedBalanceMinor)
        assertEquals(0L, sample.differenceMinor)
        assertEquals(STATUS_DRAFT, sample.status)
    }

    @Test
    fun duplicateDateUpdatesExistingRecordAndEnforcesBalanceRule() = runBlocking {
        repo.ensureSeedData()

        // Try finalizing while unbalanced -> MUST fail
        val badFinalize = repo.saveDailyRecord(
            branchName = DEFAULT_BRANCH_NAME,
            businessDate = "2026-03-25",
            previousEndingBalanceMinor = 1_250_000_00L,
            creditMinor = 250_000_00L,
            debitMinor = 500_000_00L,
            bundleCounts = CashCalculator.sampleBundleCounts(), // 1,450,000
            pettyCounts = mapOf(200_00L to 100L), // 20,000 -> total 1,470,000 != 1,500,000
            finalize = true,
            actorName = "Tester"
        )
        assertTrue(badFinalize.isFailure)

        // Saving unbalanced as draft MUST succeed and update same date (no duplicate row)
        val draftSave = repo.saveDailyRecord(
            branchName = DEFAULT_BRANCH_NAME,
            businessDate = "2026-03-25",
            previousEndingBalanceMinor = 1_250_000_00L,
            creditMinor = 250_000_00L,
            debitMinor = 500_000_00L,
            bundleCounts = CashCalculator.sampleBundleCounts(),
            pettyCounts = mapOf(200_00L to 100L),
            finalize = false,
            actorName = "Tester"
        )
        assertTrue(draftSave.isSuccess)
        assertEquals(-30_000_00L, draftSave.getOrNull()?.differenceMinor)
        assertEquals(2, repo.observeRecords(DEFAULT_BRANCH_NAME).first().size)

        // Now save balanced and finalize -> updates SAME row, status becomes FINALIZED
        val finalized = repo.saveDailyRecord(
            branchName = DEFAULT_BRANCH_NAME,
            businessDate = "2026-03-25",
            previousEndingBalanceMinor = 1_250_000_00L,
            creditMinor = 250_000_00L,
            debitMinor = 500_000_00L,
            bundleCounts = CashCalculator.sampleBundleCounts(),
            pettyCounts = CashCalculator.samplePettyCounts(),
            finalize = true,
            actorName = "Tester"
        )
        assertTrue(finalized.isSuccess)
        assertEquals(STATUS_FINALIZED, finalized.getOrNull()?.status)
        assertEquals(2, repo.observeRecords(DEFAULT_BRANCH_NAME).first().size)

        // Next working day pulls rolled-over finalized ending balance (1,500,000 ETB)
        val nextDayOpening = repo.getPreviousEndingBalanceMinor(DEFAULT_BRANCH_NAME, "2026-03-26")
        assertEquals(1_500_000_00L, nextDayOpening)

        // Audit trail captured all events for 2026-03-25
        val audits = repo.observeAuditForDate(DEFAULT_BRANCH_NAME, "2026-03-25").first()
        assertTrue(audits.size >= 3)
    }
}
