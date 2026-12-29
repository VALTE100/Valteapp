package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.data.local.AuditTrailDao
import com.example.data.local.AuditTrailEntity
import com.example.data.local.DailyCashRecordDao
import com.example.data.local.DailyCashRecordEntity
import com.example.data.local.DailyHistoryDao
import com.example.data.local.DailyHistoryEntity
import com.example.data.local.WorkingStateDao
import com.example.data.local.WorkingStateEntity
import com.example.domain.AuditTrailEntry
import com.example.domain.BUNDLE_DENOMINATIONS
import com.example.domain.CashCalculator
import com.example.domain.DEFAULT_BRANCH_NAME
import com.example.domain.DailyCashRecord
import com.example.domain.DailyHistoryEntry
import com.example.domain.DateUtils
import com.example.domain.EtbFormatter
import com.example.domain.PETTY_DENOMINATIONS
import com.example.domain.STATUS_DRAFT
import com.example.domain.STATUS_FINALIZED
import com.example.domain.WorkingStateSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Clean repository abstraction designed so local Room persistence
 * can be swapped with a PostgreSQL-backed REST API in the future.
 */
interface ValteRepository {
    fun hasSeenOnboarding(): Boolean
    fun markOnboardingSeen()
    fun getActiveUsername(): String?
    fun setActiveUsername(username: String?)
    fun getActiveWorkingDate(): String
    fun setActiveWorkingDate(isoDate: String)

    // Independent persistent working table
    suspend fun loadWorkingState(branchName: String = DEFAULT_BRANCH_NAME): WorkingStateSnapshot
    suspend fun saveWorkingState(snapshot: WorkingStateSnapshot)

    // Independent daily history (one record per working date: date, final balance, saved timestamp)
    fun observeDailyHistory(branchName: String = DEFAULT_BRANCH_NAME): Flow<List<DailyHistoryEntry>>
    suspend fun getDailyHistory(branchName: String, businessDate: String): DailyHistoryEntry?
    suspend fun getLatestHistoryBefore(branchName: String, beforeDate: String): DailyHistoryEntry?
    suspend fun getLatestHistory(branchName: String = DEFAULT_BRANCH_NAME): DailyHistoryEntry?
    suspend fun saveDailyHistory(
        branchName: String,
        businessDate: String,
        finalBalanceMinor: Long,
        savedAt: Long = System.currentTimeMillis()
    ): DailyHistoryEntry
    suspend fun deleteDailyHistory(branchName: String, businessDate: String)

    // Legacy daily records kept for migration/compatibility with existing audit views
    fun observeRecords(branchName: String = DEFAULT_BRANCH_NAME): Flow<List<DailyCashRecord>>
    fun observeAuditForDate(
        branchName: String = DEFAULT_BRANCH_NAME,
        businessDate: String
    ): Flow<List<AuditTrailEntry>>

    suspend fun getRecord(branchName: String, businessDate: String): DailyCashRecord?
    suspend fun getPreviousEndingBalanceMinor(branchName: String, businessDate: String): Long
    suspend fun getLatestFinalizedRecord(branchName: String = DEFAULT_BRANCH_NAME): DailyCashRecord?

    suspend fun saveDailyRecord(
        branchName: String,
        businessDate: String,
        previousEndingBalanceMinor: Long,
        creditMinor: Long,
        debitMinor: Long,
        bundleCounts: Map<Long, Long>,
        pettyCounts: Map<Long, Long>,
        finalize: Boolean,
        actorName: String,
        actionLabel: String? = null
    ): Result<DailyCashRecord>
}

class LocalValteRepository(
    context: Context,
    private val recordDao: DailyCashRecordDao,
    private val auditDao: AuditTrailDao,
    private val workingStateDao: WorkingStateDao,
    private val dailyHistoryDao: DailyHistoryDao
) : ValteRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("valte_prefs", Context.MODE_PRIVATE)

    override fun hasSeenOnboarding(): Boolean = prefs.getBoolean(KEY_ONBOARDING_SEEN, false)

    override fun markOnboardingSeen() {
        prefs.edit { putBoolean(KEY_ONBOARDING_SEEN, true) }
    }

    override fun getActiveUsername(): String? = prefs.getString(KEY_ACTIVE_USER, null)

    override fun setActiveUsername(username: String?) {
        prefs.edit {
            if (username == null) remove(KEY_ACTIVE_USER) else putString(KEY_ACTIVE_USER, username)
        }
    }

    override fun getActiveWorkingDate(): String {
        val today = DateUtils.todayIso()
        val stored = prefs.getString(KEY_WORKING_DATE, null)
        // Never remain stuck on a missing date or stale blank value.
        return if (stored.isNullOrBlank()) today else stored
    }

    override fun setActiveWorkingDate(isoDate: String) {
        prefs.edit { putString(KEY_WORKING_DATE, isoDate) }
    }

    override suspend fun loadWorkingState(branchName: String): WorkingStateSnapshot {
        val existing = workingStateDao.getByBranch(branchName)
        if (existing != null) {
            return existing.toDomain()
        }
        val empty = WorkingStateSnapshot(
            branchName = branchName,
            bundleCounts = CashCalculator.emptyCounts(BUNDLE_DENOMINATIONS),
            pettyCounts = CashCalculator.emptyCounts(PETTY_DENOMINATIONS),
            previousEndingBalanceMinor = DEFAULT_PREVIOUS_BALANCE_MINOR,
            creditMinor = 0L,
            debitMinor = 0L,
            updatedAt = System.currentTimeMillis()
        )
        workingStateDao.upsert(empty.toEntity())
        return empty
    }

    override suspend fun saveWorkingState(snapshot: WorkingStateSnapshot) {
        workingStateDao.upsert(snapshot.toEntity())
    }

    override fun observeDailyHistory(branchName: String): Flow<List<DailyHistoryEntry>> =
        dailyHistoryDao.observeByBranch(branchName).map { list -> list.map { it.toDomain() } }

    override suspend fun getDailyHistory(
        branchName: String,
        businessDate: String
    ): DailyHistoryEntry? =
        dailyHistoryDao.getByBranchAndDate(branchName, businessDate)?.toDomain()

    override suspend fun getLatestHistoryBefore(
        branchName: String,
        beforeDate: String
    ): DailyHistoryEntry? =
        dailyHistoryDao.getLatestBefore(branchName, beforeDate)?.toDomain()

    override suspend fun getLatestHistory(branchName: String): DailyHistoryEntry? =
        dailyHistoryDao.getLatestByBranch(branchName)?.toDomain()

    override suspend fun saveDailyHistory(
        branchName: String,
        businessDate: String,
        finalBalanceMinor: Long,
        savedAt: Long
    ): DailyHistoryEntry {
        val existing = dailyHistoryDao.getByBranchAndDate(branchName, businessDate)
        return if (existing == null) {
            val entity = DailyHistoryEntity(
                branchName = branchName,
                businessDate = businessDate,
                finalBalanceMinor = finalBalanceMinor,
                savedAt = savedAt
            )
            val id = dailyHistoryDao.insert(entity)
            entity.copy(id = id).toDomain()
        } else {
            val updated = existing.copy(
                finalBalanceMinor = finalBalanceMinor,
                savedAt = savedAt
            )
            dailyHistoryDao.update(updated)
            updated.toDomain()
        }
    }

    override suspend fun deleteDailyHistory(branchName: String, businessDate: String) {
        // Strictly deletes ONLY from daily_history; NEVER touches working_state.
        dailyHistoryDao.deleteByBranchAndDate(branchName, businessDate)
    }

    override fun observeRecords(branchName: String): Flow<List<DailyCashRecord>> =
        recordDao.observeRecordsByBranch(branchName).map { list -> list.map { it.toDomain() } }

    override fun observeAuditForDate(
        branchName: String,
        businessDate: String
    ): Flow<List<AuditTrailEntry>> =
        auditDao.observeByBranchAndDate(branchName, businessDate).map { list ->
            list.map { it.toDomain() }
        }

    override suspend fun getRecord(branchName: String, businessDate: String): DailyCashRecord? =
        recordDao.getByBranchAndDate(branchName, businessDate)?.toDomain()

    override suspend fun getPreviousEndingBalanceMinor(
        branchName: String,
        businessDate: String
    ): Long {
        val latestHistory = dailyHistoryDao.getLatestBefore(branchName, businessDate)
        if (latestHistory != null) return latestHistory.finalBalanceMinor
        val latestPrior = recordDao.getLatestFinalizedBefore(branchName, businessDate)
        return latestPrior?.physicalCashMinor ?: DEFAULT_PREVIOUS_BALANCE_MINOR
    }

    override suspend fun getLatestFinalizedRecord(branchName: String): DailyCashRecord? =
        recordDao.getLatestFinalized(branchName)?.toDomain()

    override suspend fun saveDailyRecord(
        branchName: String,
        businessDate: String,
        previousEndingBalanceMinor: Long,
        creditMinor: Long,
        debitMinor: Long,
        bundleCounts: Map<Long, Long>,
        pettyCounts: Map<Long, Long>,
        finalize: Boolean,
        actorName: String,
        actionLabel: String?
    ): Result<DailyCashRecord> {
        val bundleTotal = CashCalculator.totalBundleCashMinor(bundleCounts)
        val pettyTotal = CashCalculator.totalPettyCashMinor(pettyCounts)
        val physical = CashCalculator.physicalCashMinor(bundleTotal, pettyTotal)
        val calculated = CashCalculator.calculatedBalanceMinor(
            previousEndingBalanceMinor = previousEndingBalanceMinor,
            creditMinor = creditMinor,
            debitMinor = debitMinor
        )
        val diff = CashCalculator.differenceMinor(physical, calculated)

        if (finalize && !CashCalculator.isBalanced(diff)) {
            return Result.failure(
                IllegalStateException(
                    "Cannot finalize while unbalanced (difference: ${EtbFormatter.formatSigned(diff, true)})."
                )
            )
        }

        val now = System.currentTimeMillis()
        val existing = recordDao.getByBranchAndDate(branchName, businessDate)
        val targetStatus = if (finalize) STATUS_FINALIZED else STATUS_DRAFT

        val savedEntity: DailyCashRecordEntity
        val auditAction: String

        if (existing == null) {
            val toInsert = DailyCashRecordEntity(
                branchName = branchName,
                businessDate = businessDate,
                previousEndingBalanceMinor = previousEndingBalanceMinor,
                creditMinor = creditMinor,
                debitMinor = debitMinor,
                bundleCountsCsv = CashCalculator.encodeCounts(bundleCounts),
                pettyCountsCsv = CashCalculator.encodeCounts(pettyCounts),
                totalBundleCashMinor = bundleTotal,
                totalPettyCashMinor = pettyTotal,
                physicalCashMinor = physical,
                calculatedBalanceMinor = calculated,
                differenceMinor = diff,
                status = targetStatus,
                updatedBy = actorName,
                updatedAt = now,
                finalizedAt = if (finalize) now else null
            )
            val newId = recordDao.insertRecord(toInsert)
            savedEntity = toInsert.copy(id = newId)
            auditAction = actionLabel ?: if (finalize) "FINALIZED" else "CREATED"
        } else {
            val updated = existing.copy(
                previousEndingBalanceMinor = previousEndingBalanceMinor,
                creditMinor = creditMinor,
                debitMinor = debitMinor,
                bundleCountsCsv = CashCalculator.encodeCounts(bundleCounts),
                pettyCountsCsv = CashCalculator.encodeCounts(pettyCounts),
                totalBundleCashMinor = bundleTotal,
                totalPettyCashMinor = pettyTotal,
                physicalCashMinor = physical,
                calculatedBalanceMinor = calculated,
                differenceMinor = diff,
                status = targetStatus,
                updatedBy = actorName,
                updatedAt = now,
                finalizedAt = if (finalize) now else existing.finalizedAt
            )
            recordDao.updateRecord(updated)
            savedEntity = updated
            auditAction = actionLabel ?: when {
                finalize -> "FINALIZED"
                existing.status == STATUS_FINALIZED -> "REOPENED_DRAFT"
                else -> "UPDATED"
            }
        }

        val summary = buildString {
            append(if (finalize) "Finalized balance" else "Saved draft")
            append(" · Physical ")
            append(EtbFormatter.format(physical))
            append(" vs Calc ")
            append(EtbFormatter.format(calculated))
            if (diff != 0L) {
                append(" (Diff ")
                append(EtbFormatter.formatSigned(diff))
                append(")")
            } else {
                append(" (Balanced)")
            }
        }

        auditDao.insertAudit(
            AuditTrailEntity(
                recordId = savedEntity.id,
                branchName = branchName,
                businessDate = businessDate,
                action = auditAction,
                actorName = actorName,
                summary = summary,
                physicalCashMinor = physical,
                calculatedBalanceMinor = calculated,
                differenceMinor = diff,
                timestamp = now
            )
        )

        return Result.success(savedEntity.toDomain())
    }

    private fun DailyCashRecordEntity.toDomain(): DailyCashRecord = DailyCashRecord(
        id = id,
        branchName = branchName,
        businessDate = businessDate,
        previousEndingBalanceMinor = previousEndingBalanceMinor,
        creditMinor = creditMinor,
        debitMinor = debitMinor,
        bundleCounts = CashCalculator.decodeCounts(bundleCountsCsv, BUNDLE_DENOMINATIONS),
        pettyCounts = CashCalculator.decodeCounts(pettyCountsCsv, PETTY_DENOMINATIONS),
        totalBundleCashMinor = totalBundleCashMinor,
        totalPettyCashMinor = totalPettyCashMinor,
        physicalCashMinor = physicalCashMinor,
        calculatedBalanceMinor = calculatedBalanceMinor,
        differenceMinor = differenceMinor,
        status = status,
        updatedBy = updatedBy,
        updatedAt = updatedAt,
        finalizedAt = finalizedAt
    )

    private fun AuditTrailEntity.toDomain(): AuditTrailEntry = AuditTrailEntry(
        id = id,
        recordId = recordId,
        branchName = branchName,
        businessDate = businessDate,
        action = action,
        actorName = actorName,
        summary = summary,
        physicalCashMinor = physicalCashMinor,
        calculatedBalanceMinor = calculatedBalanceMinor,
        differenceMinor = differenceMinor,
        timestamp = timestamp
    )

    private fun WorkingStateEntity.toDomain(): WorkingStateSnapshot = WorkingStateSnapshot(
        branchName = branchName,
        bundleCounts = CashCalculator.decodeCounts(bundleCountsCsv, BUNDLE_DENOMINATIONS),
        pettyCounts = CashCalculator.decodeCounts(pettyCountsCsv, PETTY_DENOMINATIONS),
        previousEndingBalanceMinor = previousEndingBalanceMinor,
        creditMinor = creditMinor,
        debitMinor = debitMinor,
        updatedAt = updatedAt
    )

    private fun WorkingStateSnapshot.toEntity(): WorkingStateEntity = WorkingStateEntity(
        branchName = branchName,
        bundleCountsCsv = CashCalculator.encodeCounts(bundleCounts),
        pettyCountsCsv = CashCalculator.encodeCounts(pettyCounts),
        previousEndingBalanceMinor = previousEndingBalanceMinor,
        creditMinor = creditMinor,
        debitMinor = debitMinor,
        updatedAt = updatedAt
    )

    private fun DailyHistoryEntity.toDomain(): DailyHistoryEntry = DailyHistoryEntry(
        id = id,
        branchName = branchName,
        businessDate = businessDate,
        finalBalanceMinor = finalBalanceMinor,
        savedAt = savedAt
    )

    companion object {
        const val DEFAULT_PREVIOUS_BALANCE_MINOR = 0L

        private const val KEY_ONBOARDING_SEEN = "onboarding_seen"
        private const val KEY_ACTIVE_USER = "active_user"
        private const val KEY_WORKING_DATE = "working_date"
    }
}
