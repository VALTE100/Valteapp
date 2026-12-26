package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

const val BUNDLE_NOTES_COUNT = 1_000L
const val DEFAULT_BRANCH_NAME = "Main Branch"
const val STATUS_DRAFT = "DRAFT"
const val STATUS_FINALIZED = "FINALIZED"

/**
 * Denominations stored in minor units (santim: 1 ETB = 100 santim)
 * to guarantee exact banking arithmetic with zero floating-point drift.
 */
data class CashDenomination(
    val minorValue: Long,
    val label: String,
    val shortLabel: String
)

val BUNDLE_DENOMINATIONS: List<CashDenomination> = listOf(
    CashDenomination(200_00L, "ETB 200", "200"),
    CashDenomination(100_00L, "ETB 100", "100"),
    CashDenomination(50_00L, "ETB 50", "50"),
    CashDenomination(10_00L, "ETB 10", "10"),
    CashDenomination(5_00L, "ETB 5", "5")
)

val PETTY_DENOMINATIONS: List<CashDenomination> = listOf(
    CashDenomination(200_00L, "ETB 200", "200"),
    CashDenomination(100_00L, "ETB 100", "100"),
    CashDenomination(50_00L, "ETB 50", "50"),
    CashDenomination(10_00L, "ETB 10", "10"),
    CashDenomination(5_00L, "ETB 5", "5"),
    CashDenomination(1_00L, "ETB 1", "1"),
    CashDenomination(50L, "ETB 0.50", "0.50"),
    CashDenomination(25L, "ETB 0.25", "0.25"),
    CashDenomination(10L, "ETB 0.10", "0.10"),
    CashDenomination(5L, "ETB 0.05", "0.05"),
    CashDenomination(1L, "ETB 0.01", "0.01")
)

object CashCalculator {

    fun bundleValueMinor(denominationMinor: Long): Long =
        denominationMinor * BUNDLE_NOTES_COUNT

    fun bundleTotalMinor(denominationMinor: Long, bundleCount: Long): Long =
        bundleValueMinor(denominationMinor) * bundleCount.coerceAtLeast(0L)

    fun totalBundleCashMinor(bundleCounts: Map<Long, Long>): Long =
        BUNDLE_DENOMINATIONS.sumOf { denom ->
            bundleTotalMinor(denom.minorValue, bundleCounts[denom.minorValue] ?: 0L)
        }

    fun pettyRowTotalMinor(denominationMinor: Long, quantity: Long): Long =
        denominationMinor * quantity.coerceAtLeast(0L)

    fun totalPettyCashMinor(pettyCounts: Map<Long, Long>): Long =
        PETTY_DENOMINATIONS.sumOf { denom ->
            pettyRowTotalMinor(denom.minorValue, pettyCounts[denom.minorValue] ?: 0L)
        }

    fun physicalCashMinor(bundleTotalMinor: Long, pettyTotalMinor: Long): Long =
        bundleTotalMinor + pettyTotalMinor

    /**
     * Accounting Formula:
     * Calculated Balance = Previous Ending Balance + DR - CR
     */
    fun calculatedBalanceMinor(
        previousEndingBalanceMinor: Long,
        creditMinor: Long,
        debitMinor: Long
    ): Long = previousEndingBalanceMinor + debitMinor - creditMinor

    /**
     * Reconciliation Formula:
     * Difference = Physical Cash - Calculated Balance
     */
    fun differenceMinor(physicalCashMinor: Long, calculatedBalanceMinor: Long): Long =
        physicalCashMinor - calculatedBalanceMinor

    fun isBalanced(differenceMinor: Long): Boolean = differenceMinor == 0L

    fun encodeCounts(counts: Map<Long, Long>): String =
        counts.entries
            .sortedByDescending { it.key }
            .joinToString(",") { "${it.key}:${it.value.coerceAtLeast(0L)}" }

    fun decodeCounts(csv: String, denominations: List<CashDenomination>): Map<Long, Long> {
        val result = denominations.associate { it.minorValue to 0L }.toMutableMap()
        if (csv.isBlank()) return result
        csv.split(",").forEach { token ->
            val parts = token.split(":")
            if (parts.size == 2) {
                val denom = parts[0].toLongOrNull()
                val qty = parts[1].toLongOrNull()
                if (denom != null && qty != null && result.containsKey(denom)) {
                    result[denom] = qty.coerceAtLeast(0L)
                }
            }
        }
        return result
    }

    fun sampleBundleCounts(): Map<Long, Long> = mapOf(
        200_00L to 5L,  // 1,000,000 ETB
        100_00L to 3L,  //   300,000 ETB
        50_00L to 3L,   //   150,000 ETB
        10_00L to 0L,
        5_00L to 0L
    ) // Total = 1,450,000 ETB

    fun samplePettyCounts(): Map<Long, Long> = mapOf(
        200_00L to 200L, // 40,000 ETB
        100_00L to 80L,  //  8,000 ETB
        50_00L to 40L,   //  2,000 ETB
        10_00L to 0L,
        5_00L to 0L,
        1_00L to 0L,
        50L to 0L,
        25L to 0L,
        10L to 0L,
        5L to 0L,
        1L to 0L
    ) // Total = 50,000 ETB

    fun emptyCounts(denominations: List<CashDenomination>): Map<Long, Long> =
        denominations.associate { it.minorValue to 0L }
}

object EtbFormatter {
    private val symbols = DecimalFormatSymbols(Locale.US)
    private val decimalFmt = DecimalFormat("#,##0.00", symbols)
    private val wholeFmt = DecimalFormat("#,##0", symbols)

    fun format(minorUnits: Long, includeCurrency: Boolean = true): String {
        val bd = BigDecimal.valueOf(minorUnits, 2)
        val formatted = decimalFmt.format(bd)
        return if (includeCurrency) "ETB $formatted" else formatted
    }

    fun formatSigned(minorUnits: Long, includeCurrency: Boolean = false): String {
        val absText = format(kotlin.math.abs(minorUnits), includeCurrency)
        return when {
            minorUnits > 0L -> "+$absText"
            minorUnits < 0L -> "-$absText"
            else -> absText
        }
    }

    fun formatCompactNumber(minorUnits: Long): String {
        return if (minorUnits % 100L == 0L) {
            wholeFmt.format(minorUnits / 100L)
        } else {
            decimalFmt.format(BigDecimal.valueOf(minorUnits, 2))
        }
    }

    fun formatPlainInput(minorUnits: Long): String {
        if (minorUnits == 0L) return ""
        return if (minorUnits % 100L == 0L) {
            (minorUnits / 100L).toString()
        } else {
            BigDecimal.valueOf(minorUnits, 2).toPlainString()
        }
    }

    fun parseToMinor(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty()) return 0L
        return try {
            val bd = BigDecimal(cleaned)
            if (bd < BigDecimal.ZERO) return null
            bd.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact()
        } catch (_: Exception) {
            null
        }
    }
}

object DateUtils {
    const val ETHIOPIA_TIMEZONE_ID = "Africa/Addis_Ababa"

    val ethiopiaTimeZone: java.util.TimeZone
        get() = java.util.TimeZone.getTimeZone(ETHIOPIA_TIMEZONE_ID)

    private val monthNames = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun todayIso(
        epochMillis: Long = System.currentTimeMillis(),
        timeZone: java.util.TimeZone = ethiopiaTimeZone
    ): String {
        val cal = java.util.Calendar.getInstance(timeZone)
        cal.timeInMillis = epochMillis
        val y = cal.get(java.util.Calendar.YEAR)
        val m = cal.get(java.util.Calendar.MONTH) + 1
        val d = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun formatDisplayDate(isoDate: String): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val year = parts[0].toIntOrNull() ?: return isoDate
        val month = (parts[1].toIntOrNull() ?: return isoDate).coerceIn(1, 12)
        val day = parts[2].toIntOrNull() ?: return isoDate
        return "${monthNames[month - 1]} $day, $year"
    }

    fun nextCalendarDayIso(isoDate: String): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val year = parts[0].toIntOrNull() ?: return isoDate
        val month = parts[1].toIntOrNull() ?: return isoDate
        val day = parts[2].toIntOrNull() ?: return isoDate
        val cal = java.util.Calendar.getInstance(ethiopiaTimeZone)
        cal.set(year, month - 1, day, 12, 0, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
        val ny = cal.get(java.util.Calendar.YEAR)
        val nm = cal.get(java.util.Calendar.MONTH) + 1
        val nd = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", ny, nm, nd)
    }

    fun formatTimestamp(
        epochMillis: Long,
        timeZone: java.util.TimeZone = ethiopiaTimeZone
    ): String {
        val sdf = java.text.SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.US)
        sdf.timeZone = timeZone
        return sdf.format(java.util.Date(epochMillis))
    }
}

data class DailyCashRecord(
    val id: Long = 0L,
    val branchName: String,
    val businessDate: String,
    val previousEndingBalanceMinor: Long,
    val creditMinor: Long,
    val debitMinor: Long,
    val bundleCounts: Map<Long, Long>,
    val pettyCounts: Map<Long, Long>,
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

data class AuditTrailEntry(
    val id: Long = 0L,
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

data class DemoUser(
    val username: String,
    val fullName: String,
    val branchName: String
)

/**
 * Persistent cash-counting working table retained indefinitely across
 * app restarts, phone reboots, and working date changes until deliberately cleared.
 */
data class WorkingStateSnapshot(
    val branchName: String,
    val bundleCounts: Map<Long, Long>,
    val pettyCounts: Map<Long, Long>,
    val previousEndingBalanceMinor: Long,
    val creditMinor: Long,
    val debitMinor: Long,
    val updatedAt: Long
)

/**
 * Minimal daily history record storing only working date, final calculated balance,
 * and saved timestamp (one record per working date).
 */
data class DailyHistoryEntry(
    val id: Long = 0L,
    val branchName: String,
    val businessDate: String,
    val finalBalanceMinor: Long,
    val savedAt: Long
)
