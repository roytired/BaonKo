package com.baonko.app.model

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromStoredName(name: String?): AppThemeMode {
            return entries.firstOrNull { it.name == name } ?: SYSTEM
        }
    }
}

/**
 * Holds all user-configurable preferences saved offline in DataStore.
 */
data class UserSettings(
    val userName: String = "Juan",
    val currency: String = "Pesos",
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val reminderHour: Int = 7,
    val reminderMinute: Int = 0,
    val carryOverLeftover: Boolean = false
) {
    val displayName: String
        get() = userName.trim().ifEmpty { "Student" }

    val displayCurrency: String
        get() = currency.trim().ifEmpty { "Pesos" }

    val currencySymbol: String
        get() = currencySymbolFor(displayCurrency)

    val formattedReminderTime: String
        get() = formatReminderTime(reminderHour, reminderMinute)
}

/**
 * Maps common currency labels to a short symbol for the CoinsGraphic emblem.
 */
fun currencySymbolFor(currency: String): String {
    val normalized = currency.trim().lowercase(Locale.ROOT)
    return when {
        normalized.isEmpty() -> "₱"
        normalized in setOf("peso", "pesos", "php", "₱") -> "₱"
        normalized in setOf("usd", "dollar", "dollars", "$") -> "$"
        normalized in setOf("eur", "euro", "euros", "€") -> "€"
        normalized in setOf("jpy", "yen", "¥") -> "¥"
        normalized in setOf("gbp", "pound", "pounds", "£") -> "£"
        normalized in setOf("krw", "won", "₩") -> "₩"
        else -> normalized.first().uppercaseChar().toString()
    }
}

/**
 * Formats 24-hour hour/minute values into a readable 12-hour clock label (e.g. "7:00 AM").
 */
fun formatReminderTime(hour: Int, minute: Int): String {
    val safeTime = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    val formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    return safeTime.format(formatter)
}
