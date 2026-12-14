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
        assertEquals("🇵🇭", currencySymbolFor("🇵🇭"))
        assertEquals("❤️", currencySymbolFor("❤️"))
        assertEquals("👍🏽", currencySymbolFor("👍🏽"))
        assertEquals("🧑‍🎓", currencySymbolFor("🧑‍🎓"))
    }

    @Test
    fun takeSafeChars_neverSplitsSurrogatePairs() {
        val text = "A".repeat(19) + "💰"
        assertEquals("A".repeat(19), takeSafeChars(text, 20))
        assertEquals(text, takeSafeChars(text, 21))
        assertEquals("", takeSafeChars(text, 0))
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
