package com.baonko.app.model

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.round

const val MIN_BAON_AMOUNT = 0.01
const val MAX_BAON_AMOUNT = 999_999_999.99
const val MAX_NOTE_LENGTH = 80

/**
 * Represents a single baon addition (isAddition = true)
 * or purchase deduction (isAddition = false).
 */
data class BaonEntry(
    val id: Long,
    val amount: Double,
    val note: String,
    val isAddition: Boolean,
    val timeLabel: String,
    val dateKey: String = "",
    val timestampMillis: Long = 0L
)

/**
 * Rounds an amount to integer cents and avoids negative zero or non-finite values.
 */
fun normalizeAmount(amount: Double): Double {
    if (!amount.isFinite()) return 0.0
    val cents = round(amount * 100.0).toLong()
    return if (cents == 0L) 0.0 else cents / 100.0
}

/**
 * Returns true if the entry amount is finite and within [MIN_BAON_AMOUNT, MAX_BAON_AMOUNT].
 */
fun isValidEntryAmount(amount: Double): Boolean {
    if (!amount.isFinite()) return false
    val normalized = normalizeAmount(amount)
    return normalized in MIN_BAON_AMOUNT..MAX_BAON_AMOUNT
}

/**
 * Normalizes Unicode digits to ASCII, enforces at most one decimal point,
 * up to 9 integer digits, and up to 2 fractional digits.
 * Returns null if the input contains invalid characters or exceeds limits.
 */
fun sanitizeAmountInput(rawInput: String): String? {
    val builder = StringBuilder(rawInput.length)
    var dotCount = 0

    for (ch in rawInput) {
        when {
            ch == '.' -> {
                dotCount++
                if (dotCount > 1) return null
                builder.append('.')
            }
            ch.isDigit() -> {
                val digit = Character.digit(ch, 10)
                if (digit !in 0..9) return null
                builder.append(('0'.code + digit).toChar())
            }
            else -> return null
        }
    }

    val sanitized = builder.toString()
    val dotIndex = sanitized.indexOf('.')
    val integerPart = if (dotIndex == -1) sanitized else sanitized.substring(0, dotIndex)
    val fractionalPart = if (dotIndex == -1) "" else sanitized.substring(dotIndex + 1)

    if (integerPart.length > 9 || fractionalPart.length > 2) {
        return null
    }

    return sanitized
}

/**
 * Parses and validates user amount input into a normalized finite Double, or returns null.
 */
fun parseEntryAmount(rawInput: String): Double? {
    val sanitized = sanitizeAmountInput(rawInput.trim()) ?: return null
    val parsed = sanitized.toDoubleOrNull() ?: return null
    if (!isValidEntryAmount(parsed)) return null
    return normalizeAmount(parsed)
}

/**
 * Calculates the net balance from a list of entries using integer cents
 * to prevent floating-point drift.
 */
fun calculateBalance(entries: List<BaonEntry>): Double {
    val totalCents = entries.sumOf { entry ->
        if (!entry.amount.isFinite()) {
            0L
        } else {
            val cents = round(entry.amount * 100.0).toLong()
            if (entry.isAddition) cents else -cents
        }
    }
    return if (totalCents == 0L) 0.0 else totalCents / 100.0
}

/**
 * Formats whole numbers cleanly (e.g. 400.0 -> "400")
 * and keeps two decimals when needed (e.g. 20.5 -> "20.50").
 */
fun formatBaonAmount(amount: Double, locale: Locale = Locale.getDefault()): String {
    val normalized = normalizeAmount(amount)
    val cents = round(normalized * 100.0).toLong()
    val isWholeNumber = cents % 100L == 0L
    val pattern = if (isWholeNumber) "#,##0" else "#,##0.00"
    val symbols = DecimalFormatSymbols.getInstance(locale)
    return DecimalFormat(pattern, symbols).format(normalized)
}

/**
 * Sample entries for Milestone 1 preview & in-memory testing.
 * Total starting balance: 500 - 20 - 80 = 400 Pesos.
 */
val sampleBaonEntries = listOf(
    BaonEntry(
        id = 3L,
        amount = 80.0,
        note = "Lunch",
        isAddition = false,
        timeLabel = "12:10 PM"
    ),
    BaonEntry(
        id = 2L,
        amount = 20.0,
        note = "Soda",
        isAddition = false,
        timeLabel = "10:15 AM"
    ),
    BaonEntry(
        id = 1L,
        amount = 500.0,
        note = "Daily Allowance",
        isAddition = true,
        timeLabel = "7:30 AM"
    )
)
