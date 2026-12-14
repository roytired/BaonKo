package com.baonko.app.model

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class UserSettingsTest {

    @Test
    fun currencySymbolFor_mapsCommonCurrenciesAndPreservesEmojiCodePoints() {
        assertEquals("₱", currencySymbolFor("Pesos"))
        assertEquals("₱", currencySymbolFor("PHP"))
        assertEquals("$", currencySymbolFor("USD"))
        assertEquals("€", currencySymbolFor("EUR"))
        assertEquals("¥", currencySymbolFor("Yen"))
        assertEquals("B", currencySymbolFor("Baht"))
        assertEquals("💰", currencySymbolFor("💰"))
    }

    @Test
    fun formatReminderTime_formatsMorningAndEveningTimes() {
        assertEquals("7:00 AM", formatReminderTime(7, 0, Locale.US))
        assertEquals("12:30 PM", formatReminderTime(12, 30, Locale.US))
        assertEquals("8:05 PM", formatReminderTime(20, 5, Locale.US))
    }

    @Test
    fun displayFallbacks_useDefaultsWhenBlank() {
        val blankSettings = UserSettings(userName = "   ", currency = "")
        assertEquals("Student", blankSettings.displayName)
        assertEquals("Pesos", blankSettings.displayCurrency)
        assertEquals("₱", blankSettings.currencySymbol)
    }
}
