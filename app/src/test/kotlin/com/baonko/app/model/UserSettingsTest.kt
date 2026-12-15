package com.baonko.app.model

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun userSettings_defaultsKeepBackwardCompatibleCustomizationFlags() {
        val defaults = UserSettings()
        assertEquals(AppColorPalette.MONEY_GREEN, defaults.colorPalette)
        assertFalse(defaults.useDynamicColor)
        assertFalse(defaults.disableAnimations)
    }

    @Test
    fun colorPaletteFromStoredName_resolvesAllValidEntriesAndFallsBackToMoneyGreen() {
        AppColorPalette.entries.forEach { palette ->
            assertEquals(palette, AppColorPalette.fromStoredName(palette.name))
        }
        assertEquals(AppColorPalette.MONEY_GREEN, AppColorPalette.fromStoredName(null))
        assertEquals(AppColorPalette.MONEY_GREEN, AppColorPalette.fromStoredName(""))
        assertEquals(AppColorPalette.MONEY_GREEN, AppColorPalette.fromStoredName("UNKNOWN_PALETTE"))
    }

    @Test
    fun areAppAnimationsEnabled_requiresBothInAppAndSystemAnimationsActive() {
        assertTrue(areAppAnimationsEnabled(disableAnimations = false, systemAnimationsDisabled = false))
        assertFalse(areAppAnimationsEnabled(disableAnimations = true, systemAnimationsDisabled = false))
        assertFalse(areAppAnimationsEnabled(disableAnimations = false, systemAnimationsDisabled = true))
        assertFalse(areAppAnimationsEnabled(disableAnimations = true, systemAnimationsDisabled = true))
    }

    @Test
    fun themeModeFromStoredName_resolvesAllValidEntriesAndFallsBackToSystem() {
        AppThemeMode.entries.forEach { mode ->
            assertEquals(mode, AppThemeMode.fromStoredName(mode.name))
        }
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStoredName(null))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStoredName(""))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStoredName("UNKNOWN"))
    }

    @Test
    fun formatReminderTime_handlesMidnightAndClampsOutOfRangeValues() {
        assertEquals("12:00 AM", formatReminderTime(0, 0, Locale.US))
        assertEquals("12:00 AM", formatReminderTime(-5, -1, Locale.US))
        assertEquals("11:59 PM", formatReminderTime(99, 99, Locale.US))
    }
}
