package com.baonko.app.model

import com.baonko.app.ui.components.coinStackLevel
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BaonEntryTest {
    @Test
    fun calculateBalance_withSampleEntries_returns400() {
        val balance = calculateBalance(sampleBaonEntries)
        assertEquals(400.0, balance, 0.001)
    }

    @Test
    fun calculateBalance_eliminatesFloatingPointDrift() {
        val entries = listOf(
            BaonEntry(id = 1L, amount = 20.30, note = "Lunch", isAddition = false, timeLabel = "12:00 PM"),
            BaonEntry(id = 2L, amount = 10.20, note = "Baon", isAddition = true, timeLabel = "1:00 PM"),
            BaonEntry(id = 3L, amount = 10.10, note = "Baon", isAddition = true, timeLabel = "2:00 PM")
        )
        val balance = calculateBalance(entries)
        assertEquals(0.0, balance, 0.0)
        assertEquals("0", formatBaonAmount(balance, Locale.US))
    }

    @Test
    fun formatBaonAmount_formatsWholeAndDecimalNumbers() {
        assertEquals("400", formatBaonAmount(400.0, Locale.US))
        assertEquals("1,250", formatBaonAmount(1250.0, Locale.US))
        assertEquals("20.50", formatBaonAmount(20.5, Locale.US))
        assertEquals("1.250,50", formatBaonAmount(1250.5, Locale.GERMANY))
        assertEquals("0", formatBaonAmount(-0.0, Locale.US))
        assertEquals("100", formatBaonAmount(100.0 + 0.1 + 0.2 - 0.3, Locale.US))
    }

    @Test
    fun coinStackLevel_scalesWithBaonBalanceAndHandlesNonFinite() {
        assertEquals(0, coinStackLevel(-50.0))
        assertEquals(0, coinStackLevel(0.0))
        assertEquals(0, coinStackLevel(0.1 + 0.2 - 0.3))
        assertEquals(0, coinStackLevel(Double.NaN))
        assertEquals(0, coinStackLevel(Double.POSITIVE_INFINITY))
        assertEquals(1, coinStackLevel(50.0))
        assertEquals(2, coinStackLevel(150.0))
        assertEquals(3, coinStackLevel(400.0))
        assertEquals(4, coinStackLevel(600.0))
        assertEquals(5, coinStackLevel(1000.0))
    }

    @Test
    fun sanitizeAmountInput_normalizesUnicodeDigitsAndEnforcesBounds() {
        assertEquals("123.45", sanitizeAmountInput("123.45"))
        assertEquals("123.45", sanitizeAmountInput("１２３.４５"))
        assertNull(sanitizeAmountInput("12.345"))
        assertNull(sanitizeAmountInput("12..3"))
        assertNull(sanitizeAmountInput("1234567890"))
        assertNull(sanitizeAmountInput("-50"))
    }

    @Test
    fun parseEntryAmount_validatesMinMaxAndZero() {
        assertNull(parseEntryAmount(""))
        assertNull(parseEntryAmount("0"))
        assertNull(parseEntryAmount("0.001"))
        assertNull(parseEntryAmount("-10"))
        assertNull(parseEntryAmount("1000000000"))
        assertEquals(0.01, parseEntryAmount("0.01")!!, 0.0)
        assertEquals(MAX_BAON_AMOUNT, parseEntryAmount("999999999.99")!!, 0.0)
    }
}
