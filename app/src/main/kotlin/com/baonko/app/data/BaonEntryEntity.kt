package com.baonko.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.baonko.app.model.BaonEntry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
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
 * Formats an epoch timestamp into a readable local clock time (e.g., "10:30 AM").
 */
fun formatEntryTime(
    timestampMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault()
): String {
    val formatter = DateTimeFormatter.ofPattern("h:mm a", locale)
    return Instant.ofEpochMilli(timestampMillis)
        .atZone(zoneId)
        .format(formatter)
}

/**
 * Converts a database row into the simple UI model used by HomeScreen.
 */
fun BaonEntryEntity.toModel(zoneId: ZoneId = ZoneId.systemDefault()): BaonEntry {
    return BaonEntry(
        id = id,
        amount = amount,
        note = note,
        isAddition = isAddition,
        timeLabel = formatEntryTime(timestampMillis, zoneId),
        dateKey = dateKey,
        timestampMillis = timestampMillis
    )
}
