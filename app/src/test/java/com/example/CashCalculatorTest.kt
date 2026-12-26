package com.example

import com.example.domain.CashCalculator
import com.example.domain.EtbFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CashCalculatorTest {

    @Test
    fun section12SampleDataBalancesExactly() {
        val bundleTotal = CashCalculator.totalBundleCashMinor(CashCalculator.sampleBundleCounts())
        val pettyTotal = CashCalculator.totalPettyCashMinor(CashCalculator.samplePettyCounts())
        val physicalCash = CashCalculator.physicalCashMinor(bundleTotal, pettyTotal)
        val calculatedBalance = CashCalculator.calculatedBalanceMinor(
            previousEndingBalanceMinor = 1_250_000_00L,
            creditMinor = 250_000_00L,
            debitMinor = 500_000_00L
        )
        val difference = CashCalculator.differenceMinor(physicalCash, calculatedBalance)

        assertEquals(1_450_000_00L, bundleTotal)
        assertEquals(50_000_00L, pettyTotal)
        assertEquals(1_500_000_00L, physicalCash)
        assertEquals(1_500_000_00L, calculatedBalance)
        assertEquals(0L, difference)
        assertTrue(CashCalculator.isBalanced(difference))
    }

    @Test
    fun bundleFormulaMultipliesBy1000Notes() {
        assertEquals(200_000_00L, CashCalculator.bundleValueMinor(200_00L))
        assertEquals(1_000_000_00L, CashCalculator.bundleTotalMinor(200_00L, 5L))
        assertEquals(5_000_00L, CashCalculator.bundleValueMinor(5_00L))
        assertEquals(15_000_00L, CashCalculator.bundleTotalMinor(5_00L, 3L))
    }

    @Test
    fun pettyCoinsCalculateExactSantimWithoutFloatingPointError() {
        val coins = mapOf(
            50L to 3L,  // 1.50
            25L to 2L,  // 0.50
            10L to 4L,  // 0.40
            5L to 3L,   // 0.15
            1L to 7L    // 0.07
        )
        val total = CashCalculator.totalPettyCashMinor(coins)
        assertEquals(2_62L, total)
        assertEquals("ETB 2.62", EtbFormatter.format(total))
    }

    @Test
    fun unbalancedDifferenceDetectedCorrectly() {
        val diffShort = CashCalculator.differenceMinor(1_499_500_00L, 1_500_000_00L)
        assertEquals(-500_00L, diffShort)
        assertFalse(CashCalculator.isBalanced(diffShort))
        assertEquals("-ETB 500.00", EtbFormatter.formatSigned(diffShort, includeCurrency = true))

        val diffOver = CashCalculator.differenceMinor(1_500_250_50L, 1_500_000_00L)
        assertEquals(250_50L, diffOver)
        assertFalse(CashCalculator.isBalanced(diffOver))
        assertEquals("+ETB 250.50", EtbFormatter.formatSigned(diffOver, includeCurrency = true))
    }

    @Test
    fun etbInputParserHandlesCommasAndDecimals() {
        assertEquals(500_000_00L, EtbFormatter.parseToMinor("500,000"))
        assertEquals(250_000_75L, EtbFormatter.parseToMinor("250000.75"))
        assertEquals(0L, EtbFormatter.parseToMinor(""))
        assertEquals(null, EtbFormatter.parseToMinor("-10"))
    }

    @Test
    fun ethiopiaTimezoneComputesWorkingDateCorrectly() {
        val utc = java.util.TimeZone.getTimeZone("UTC")
        // 2026-12-25 20:59:00 UTC == 2026-12-25 23:59:00 EAT (Africa/Addis_Ababa, UTC+3)
        val beforeMidnightEat = java.util.Calendar.getInstance(utc).apply {
            set(2026, java.util.Calendar.DECEMBER, 25, 20, 59, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals("2026-12-25", com.example.domain.DateUtils.todayIso(beforeMidnightEat))

        // 2026-12-25 21:01:00 UTC == 2026-12-26 00:01:00 EAT (next working day in Ethiopia)
        val afterMidnightEat = java.util.Calendar.getInstance(utc).apply {
            set(2026, java.util.Calendar.DECEMBER, 25, 21, 1, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals("2026-12-26", com.example.domain.DateUtils.todayIso(afterMidnightEat))
        assertEquals("2026-12-27", com.example.domain.DateUtils.nextCalendarDayIso("2026-12-26"))
    }
}
