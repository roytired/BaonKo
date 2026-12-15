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

enum class AppColorPalette(val label: String) {
    MONEY_GREEN("Green"),
    OCEAN_BLUE("Ocean"),
    BERRY_PURPLE("Berry"),
    SUNSET_AMBER("Amber"),
    NEUTRAL_SLATE("Slate");

    companion object {
        fun fromStoredName(name: String?): AppColorPalette {
            return entries.firstOrNull { it.name == name } ?: MONEY_GREEN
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
    val colorPalette: AppColorPalette = AppColorPalette.MONEY_GREEN,
    val useDynamicColor: Boolean = false,
    val disableAnimations: Boolean = false,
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
 * Returns true when both the in-app and Android system animation settings allow motion.
 */
fun areAppAnimationsEnabled(
    disableAnimations: Boolean,
    systemAnimationsDisabled: Boolean
): Boolean = !disableAnimations && !systemAnimationsDisabled

/**
 * Truncates [input] to at most [maxLength] UTF-16 code units without splitting a surrogate pair.
 */
fun takeSafeChars(input: String, maxLength: Int): String {
    if (maxLength <= 0 || input.isEmpty()) return ""
    if (input.length <= maxLength) return input
    val safeEnd = if (Character.isHighSurrogate(input[maxLength - 1])) {
        maxLength - 1
    } else {
        maxLength
    }
    return input.substring(0, safeEnd)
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
            val firstGrapheme = firstGraphemeCluster(trimmed)
            if (Character.isLetter(firstCodePoint)) {
                firstGrapheme.uppercase(Locale.ROOT)
            } else {
                firstGrapheme
            }
        }
    }
}

private fun firstGraphemeCluster(text: String): String {
    if (text.isEmpty()) return ""
    val firstCodePoint = text.codePointAt(0)
    var endIndex = Character.charCount(firstCodePoint)

    // Join paired Regional Indicator flags (e.g., 🇵🇭)
    if (firstCodePoint in 0x1F1E6..0x1F1FF && endIndex < text.length) {
        val nextCodePoint = text.codePointAt(endIndex)
        if (nextCodePoint in 0x1F1E6..0x1F1FF) {
            endIndex += Character.charCount(nextCodePoint)
        }
    }

    while (endIndex < text.length) {
        val nextCodePoint = text.codePointAt(endIndex)
        if (nextCodePoint == 0x200D) {
            val afterZwj = endIndex + Character.charCount(nextCodePoint)
            if (afterZwj < text.length) {
                val joinedCodePoint = text.codePointAt(afterZwj)
                endIndex = afterZwj + Character.charCount(joinedCodePoint)
                continue
            } else {
                break
            }
        } else if (isGraphemeExtendCodePoint(nextCodePoint)) {
            endIndex += Character.charCount(nextCodePoint)
        } else {
            break
        }
    }

    return text.substring(0, endIndex)
}

private fun isGraphemeExtendCodePoint(codePoint: Int): Boolean {
    if (codePoint == 0xFE0E || codePoint == 0xFE0F || codePoint == 0x20E3) return true
    if (codePoint in 0x1F3FB..0x1F3FF) return true
    return when (Character.getType(codePoint).toByte()) {
        Character.NON_SPACING_MARK,
        Character.ENCLOSING_MARK,
        Character.COMBINING_SPACING_MARK -> true
        else -> false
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
