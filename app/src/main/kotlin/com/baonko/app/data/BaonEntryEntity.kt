package com.baonko.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.baonko.app.model.BaonEntry
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

/**
 * Room table storing every baon addition and purchase deduction offline.
 */
@Entity(tableName = "baon_entries")
data class BaonEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val amount: Double,
    val note: String,
    val isAddition: Boolean,
    val timestampMillis: Long,
    val dateKey: String // Format: YYYY-MM-DD in device local timezone (e.g. "2026-12-14")
)

/**
 * Returns today's date string in the device's local timezone (e.g. "2026-12-14").
 */
fun todayDateKey(): String = LocalDate.now().toString()

/**
 * Converts a database row into the simple UI model used by HomeScreen.
 */
fun BaonEntryEntity.toModel(): BaonEntry {
    val formatter = SimpleDateFormat("h:mm a", Locale.getDefault())
    return BaonEntry(
        id = id,
        amount = amount,
        note = note,
        isAddition = isAddition,
        timeLabel = formatter.format(Date(timestampMillis))
    )
}
