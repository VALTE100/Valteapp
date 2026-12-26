package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM demo_users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun findByUsername(username: String): UserAccountEntity?

    @Query("SELECT COUNT(*) FROM demo_users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserAccountEntity)
}

@Dao
interface DailyCashRecordDao {
    @Query(
        "SELECT * FROM daily_cash_records " +
            "WHERE branchName = :branchName " +
            "ORDER BY businessDate DESC"
    )
    fun observeRecordsByBranch(branchName: String): Flow<List<DailyCashRecordEntity>>

    @Query(
        "SELECT * FROM daily_cash_records " +
            "WHERE branchName = :branchName AND businessDate = :businessDate " +
            "LIMIT 1"
    )
    suspend fun getByBranchAndDate(
        branchName: String,
        businessDate: String
    ): DailyCashRecordEntity?

    @Query(
        "SELECT * FROM daily_cash_records " +
            "WHERE branchName = :branchName AND status = 'FINALIZED' AND businessDate < :beforeDate " +
            "ORDER BY businessDate DESC LIMIT 1"
    )
    suspend fun getLatestFinalizedBefore(
        branchName: String,
        beforeDate: String
    ): DailyCashRecordEntity?

    @Query(
        "SELECT * FROM daily_cash_records " +
            "WHERE branchName = :branchName AND status = 'FINALIZED' " +
            "ORDER BY businessDate DESC LIMIT 1"
    )
    suspend fun getLatestFinalized(branchName: String): DailyCashRecordEntity?

    @Query("SELECT COUNT(*) FROM daily_cash_records")
    suspend fun countRecords(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRecord(record: DailyCashRecordEntity): Long

    @Update
    suspend fun updateRecord(record: DailyCashRecordEntity)
}

@Dao
interface AuditTrailDao {
    @Query(
        "SELECT * FROM audit_trail " +
            "WHERE branchName = :branchName AND businessDate = :businessDate " +
            "ORDER BY timestamp DESC, id DESC"
    )
    fun observeByBranchAndDate(
        branchName: String,
        businessDate: String
    ): Flow<List<AuditTrailEntity>>

    @Query(
        "SELECT * FROM audit_trail " +
            "WHERE branchName = :branchName " +
            "ORDER BY timestamp DESC, id DESC"
    )
    fun observeAllByBranch(branchName: String): Flow<List<AuditTrailEntity>>

    @Insert
    suspend fun insertAudit(entry: AuditTrailEntity)
}

@Dao
interface WorkingStateDao {
    @Query("SELECT * FROM working_state WHERE branchName = :branchName LIMIT 1")
    suspend fun getByBranch(branchName: String): WorkingStateEntity?

    @Query("SELECT * FROM working_state WHERE branchName = :branchName LIMIT 1")
    fun observeByBranch(branchName: String): Flow<WorkingStateEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: WorkingStateEntity)

    @Query("SELECT COUNT(*) FROM working_state")
    suspend fun count(): Int
}

@Dao
interface DailyHistoryDao {
    @Query(
        "SELECT * FROM daily_history " +
            "WHERE branchName = :branchName " +
            "ORDER BY businessDate DESC"
    )
    fun observeByBranch(branchName: String): Flow<List<DailyHistoryEntity>>

    @Query(
        "SELECT * FROM daily_history " +
            "WHERE branchName = :branchName AND businessDate = :businessDate " +
            "LIMIT 1"
    )
    suspend fun getByBranchAndDate(
        branchName: String,
        businessDate: String
    ): DailyHistoryEntity?

    @Query(
        "SELECT * FROM daily_history " +
            "WHERE branchName = :branchName AND businessDate < :beforeDate " +
            "ORDER BY businessDate DESC LIMIT 1"
    )
    suspend fun getLatestBefore(
        branchName: String,
        beforeDate: String
    ): DailyHistoryEntity?

    @Query(
        "SELECT * FROM daily_history " +
            "WHERE branchName = :branchName " +
            "ORDER BY businessDate DESC LIMIT 1"
    )
    suspend fun getLatestByBranch(branchName: String): DailyHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: DailyHistoryEntity): Long

    @Update
    suspend fun update(entry: DailyHistoryEntity)

    @Query(
        "DELETE FROM daily_history " +
            "WHERE branchName = :branchName AND businessDate = :businessDate"
    )
    suspend fun deleteByBranchAndDate(branchName: String, businessDate: String)

    @Query("SELECT COUNT(*) FROM daily_history")
    suspend fun count(): Int
}
