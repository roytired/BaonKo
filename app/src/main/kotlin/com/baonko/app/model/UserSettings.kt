package com.baonko.app.model

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

const val MAX_USER_NAME_LENGTH = 40
const val MAX_CURRENCY_LENGTH = 20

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
    val carryOverLeftover: Boolean = false,
    val hasRequestedNotificationPermission: Boolean = false,
    val lastReminderZoneSignature: String = ""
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
 * Maps common currency labels to a short symbol for the balance graphic emblem.
 */
fun currencySymbolFor(currency: String): String {
    val trimmed = currency.trim()
    val normalized = trimmed.lowercase(Locale.ROOT)
    return when {
        normalized.isEmpty() -> "₱"
        normalized in setOf("peso", "pesos", "php", "₱") -> "₱"
        normalized in setOf("usd", "dollar", "dollars", "$") -> "$"
        normalized in setOf("eur", "euro", "euros", "€") -> "€"
        normalized in setOf("jpy", "yen", "¥") -> "¥"
        normalized in setOf("gbp", "pound", "pounds", "£") -> "£"
        normalized in setOf("krw", "won", "₩") -> "₩"
        else -> {
            val firstCodePoint = trimmed.codePointAt(0)
            val charCount = Character.charCount(firstCodePoint)
            val firstGrapheme = trimmed.substring(0, charCount)
            if (Character.isLetter(firstCodePoint)) {
                firstGrapheme.uppercase(Locale.ROOT)
            } else {
                firstGrapheme
            }
        }
    }
}

/**
 * Returns true when the user's configured currency represents Philippine Pesos.
 */
fun isPhpCurrency(currency: String): Boolean {
    val normalized = currency.trim().lowercase(Locale.ROOT)
    return normalized.isEmpty() || normalized in setOf("peso", "pesos", "php", "₱")
}

/**
 * Formats 24-hour hour/minute values into a readable 12-hour clock label (e.g. "7:00 AM").
 */
fun formatReminderTime(hour: Int, minute: Int, locale: Locale = Locale.getDefault()): String {
    val safeTime = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    val formatter = DateTimeFormatter.ofPattern("h:mm a", locale)
    return safeTime.format(formatter)
}
