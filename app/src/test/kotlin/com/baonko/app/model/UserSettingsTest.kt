package com.baonko.app.model

import org.junit.Assert.assertEquals
import org.junit.Test

class UserSettingsTest {

    @Test
    fun currencySymbolFor_mapsCommonCurrencies() {
        assertEquals("₱", currencySymbolFor("Pesos"))
        assertEquals("₱", currencySymbolFor("PHP"))
        assertEquals("$", currencySymbolFor("USD"))
        assertEquals("€", currencySymbolFor("EUR"))
        assertEquals("¥", currencySymbolFor("Yen"))
        assertEquals("B", currencySymbolFor("Baht"))
    }

    @Test
    fun formatReminderTime_formatsMorningAndEveningTimes() {
        assertEquals("7:00 AM", formatReminderTime(7, 0))
        assertEquals("12:30 PM", formatReminderTime(12, 30))
        assertEquals("8:05 PM", formatReminderTime(20, 5))
    }

    @Test
    fun displayFallbacks_useDefaultsWhenBlank() {
        val blankSettings = UserSettings(userName = "   ", currency = "")
        assertEquals("Student", blankSettings.displayName)
        assertEquals("Pesos", blankSettings.displayCurrency)
        assertEquals("₱", blankSettings.currencySymbol)
    }
}
