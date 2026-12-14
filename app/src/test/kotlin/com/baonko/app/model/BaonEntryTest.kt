package com.baonko.app.model

import com.baonko.app.ui.components.coinStackLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class BaonEntryTest {
    @Test
    fun calculateBalance_withSampleEntries_returns400() {
        val balance = calculateBalance(sampleBaonEntries)
        assertEquals(400.0, balance, 0.001)
    }

    @Test
    fun formatBaonAmount_formatsWholeAndDecimalNumbers() {
        assertEquals("400", formatBaonAmount(400.0))
        assertEquals("1,250", formatBaonAmount(1250.0))
        assertEquals("20.50", formatBaonAmount(20.5))
    }

    @Test
    fun coinStackLevel_scalesWithBaonBalance() {
        assertEquals(0, coinStackLevel(-50.0))
        assertEquals(0, coinStackLevel(0.0))
        assertEquals(1, coinStackLevel(50.0))
        assertEquals(2, coinStackLevel(150.0))
        assertEquals(3, coinStackLevel(400.0))
        assertEquals(4, coinStackLevel(600.0))
        assertEquals(5, coinStackLevel(1000.0))
    }
}
