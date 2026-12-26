package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "demo_users")
data class UserAccountEntity(
    @PrimaryKey val username: String,
    val fullName: String,
    val passwordSalt: String,
    val passwordHash: String,
    val branchName: String,
    val createdAt: Long
)

/**
 * Unique index on (branchName, businessDate) guarantees at database level
 * that duplicate daily records cannot be created for the same branch and date.
 */
@Entity(
    tableName = "daily_cash_records",
    indices = [
        Index(value = ["branchName", "businessDate"], unique = true)
    ]
)
data class DailyCashRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val branchName: String,
    val businessDate: String,
    val previousEndingBalanceMinor: Long,
    val creditMinor: Long,
    val debitMinor: Long,
    val bundleCountsCsv: String,
    val pettyCountsCsv: String,
    val totalBundleCashMinor: Long,
    val totalPettyCashMinor: Long,
    val physicalCashMinor: Long,
    val calculatedBalanceMinor: Long,
    val differenceMinor: Long,
    val status: String,
    val updatedBy: String,
    val updatedAt: Long,
    val finalizedAt: Long?
)

@Entity(
    tableName = "audit_trail",
    indices = [Index(value = ["recordId"]), Index(value = ["branchName", "businessDate"])]
)
data class AuditTrailEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val recordId: Long,
    val branchName: String,
    val businessDate: String,
    val action: String,
    val actorName: String,
    val summary: String,
    val physicalCashMinor: Long,
    val calculatedBalanceMinor: Long,
    val differenceMinor: Long,
    val timestamp: Long
)
