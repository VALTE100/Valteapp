package com.example

import com.example.ui.screens.CurrencyInputFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyCalculationFormatterTest {

    @Test
    fun testCase1_blankInputIsZero() {
        assertEquals("", CurrencyInputFormatter.formatInput("", 0).text)
        assertEquals(0L, CurrencyInputFormatter.parseToMinor(""))
    }

    @Test
    fun testCase2_cr500000FormatsAndNormalizesOnBlur() {
        val typed = CurrencyInputFormatter.formatInput("500000", 6)
        assertEquals("500,000", typed.text)
        assertEquals(7, typed.cursorOffset)
        assertEquals("500,000.00", CurrencyInputFormatter.normalizeOnBlur(typed.text))
        assertEquals(500_000_00L, CurrencyInputFormatter.parseToMinor(typed.text))
    }

    @Test
    fun testCase3_drAddsAndCrSubtractsInCalculatedBalance() {
        val dr = CurrencyInputFormatter.parseToMinor("500,000.00")
        val cr = CurrencyInputFormatter.parseToMinor("250,000.00")
        val previous = 1_250_000_00L
        assertEquals(1_750_000_00L, previous + dr)
        assertEquals(1_500_000_00L, previous + dr - cr)
    }

    @Test
    fun testCase4_thirdDecimalDigitIgnored() {
        val res = CurrencyInputFormatter.formatInput("123456.789", 10)
        assertEquals("123,456.78", res.text)
    }

    @Test
    fun testCase5_pasteStripsInvalidCharacters() {
        val res = CurrencyInputFormatter.formatInput("abc 1,234.5x", 12)
        assertEquals("1,234.5", res.text)
        assertEquals("1,234.50", CurrencyInputFormatter.normalizeOnBlur(res.text))
    }

    @Test
    fun leadingZerosAndLeadingDotHandledCleanly() {
        assertEquals("7", CurrencyInputFormatter.formatInput("007", 3).text)
        assertEquals("0.5", CurrencyInputFormatter.formatInput("0.5", 3).text)
        assertEquals("0.", CurrencyInputFormatter.formatInput(".", 1).text)
        assertEquals("", CurrencyInputFormatter.normalizeOnBlur("0."))
    }

    @Test
    fun caretRestoresCorrectlyAfterCommaInsertion() {
        // Typing "5000" with caret after '5' (rawCursor = 1) -> "5,000" with caret at 1
        val res1 = CurrencyInputFormatter.formatInput("5000", 1)
        assertEquals("5,000", res1.text)
        assertEquals(1, res1.cursorOffset)

        // Typing "1234567" with caret after '4' (rawCursor = 4) -> "1,234,567" with caret at 5
        val res2 = CurrencyInputFormatter.formatInput("1234567", 4)
        assertEquals("1,234,567", res2.text)
        assertEquals(5, res2.cursorOffset)
    }
}
