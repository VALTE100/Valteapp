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
        val bundles = mapOf(
            200_00L to 5L,
            100_00L to 3L,
            50_00L to 3L,
            10_00L to 0L,
            5_00L to 0L
        )
        val petty = mapOf(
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
        val bundleTotal = CashCalculator.totalBundleCashMinor(bundles)
        val pettyTotal = CashCalculator.totalPettyCashMinor(petty)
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

    @Test
    fun formatCashBookSlipIncludesAllFourSectionsAndDenominations() {
        val state = com.example.ui.ValteUiState(
            branchName = "Main Branch",
            workingDate = "2026-12-29",
            previousEndingBalanceMinor = 85_632_80L,
            bundleCounts = mapOf(
                200_00L to 2L,
                100_00L to 1L,
                50_00L to 0L,
                10_00L to 0L,
                5_00L to 0L
            ),
            pettyCounts = mapOf(
                200_00L to 1L,
                100_00L to 0L,
                50_00L to 0L,
                10_00L to 0L,
                5_00L to 0L,
                1_00L to 0L,
                50L to 2L,
                25L to 0L,
                10L to 0L,
                5L to 1L,
                1L to 3L
            ),
            debitMinor = 10_000_00L,
            creditMinor = 5_000_00L
        )

        val slip = com.example.ui.components.formatCashBookSlip(state, includeDenominations = true)

        assertTrue(slip.contains("A. BUNDLE CASH"))
        assertTrue(slip.contains("ETB 200 | 2 | 2,000 | 400,000.00"))
        assertTrue(slip.contains("ETB 100 | 1 | 1,000 | 100,000.00"))
        assertTrue(slip.contains("ETB 5 | 0 | 0 | 0.00"))
        assertTrue(slip.contains("Bundle Cash Subtotal: ETB 500,000.00"))

        assertTrue(slip.contains("B. PETTY CASH"))
        assertTrue(slip.contains("BIRR"))
        assertTrue(slip.contains("SANTIM"))
        assertTrue(slip.contains("ETB 0.50 | 2 | 1.00"))
        assertTrue(slip.contains("ETB 0.05 | 1 | 0.05"))
        assertTrue(slip.contains("ETB 0.01 | 3 | 0.03"))
        assertTrue(slip.contains("Petty Cash Subtotal: ETB 201.08"))

        assertTrue(slip.contains("C. TOTAL PHYSICAL CASH"))
        assertTrue(slip.contains("Total Physical Cash: ETB 500,201.08"))

        assertTrue(slip.contains("D. CASH BOOK ENTRY"))
        assertTrue(slip.contains("Previous Ending Balance: ETB 85,632.80"))
        assertTrue(slip.contains("DR (+ Debit):            ETB 10,000.00"))
        assertTrue(slip.contains("CR (- Credit):           ETB 5,000.00"))
        assertTrue(slip.contains("Today Ending Balance:    ETB 90,632.80"))
        assertTrue(slip.contains("Difference:              +ETB 409,568.28"))
    }
}
