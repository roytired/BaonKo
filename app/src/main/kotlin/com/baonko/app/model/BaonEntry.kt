package com.baonko.app.model

import java.text.DecimalFormat

/**
 * Represents a single baon addition (isAddition = true)
 * or purchase deduction (isAddition = false).
 */
data class BaonEntry(
    val id: Long,
    val amount: Double,
    val note: String,
    val isAddition: Boolean,
    val timeLabel: String
)

/**
 * Calculates the net balance from a list of entries.
 */
fun calculateBalance(entries: List<BaonEntry>): Double {
    return entries.sumOf { entry ->
        if (entry.isAddition) entry.amount else -entry.amount
    }
}

/**
 * Formats whole numbers cleanly (e.g. 400.0 -> "400")
 * and keeps two decimals when needed (e.g. 20.5 -> "20.50").
 */
fun formatBaonAmount(amount: Double): String {
    val isWholeNumber = amount % 1.0 == 0.0
    val pattern = if (isWholeNumber) "#,##0" else "#,##0.00"
    return DecimalFormat(pattern).format(amount)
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
