package com.baonko.app.notifications

import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderSchedulerTest {

    private val manilaZone = ZoneId.of("Asia/Manila")

    @Test
    fun calculateInitialDelayMillis_whenTargetIsLaterToday_returnsSameDayDelay() {
        val now = ZonedDateTime.of(2026, 12, 14, 6, 0, 0, 0, manilaZone)
        val delayMillis = ReminderScheduler.calculateInitialDelayMillis(
            targetHour = 7,
            targetMinute = 30,
            now = now
        )
        assertEquals(TimeUnit.MINUTES.toMillis(90), delayMillis)
    }

    @Test
    fun calculateInitialDelayMillis_whenTargetAlreadyPassed_schedulesTomorrow() {
        val now = ZonedDateTime.of(2026, 12, 14, 12, 0, 0, 0, manilaZone)
        val delayMillis = ReminderScheduler.calculateInitialDelayMillis(
            targetHour = 7,
            targetMinute = 0,
            now = now
        )
        assertEquals(TimeUnit.HOURS.toMillis(19), delayMillis)
    }

    @Test
    fun calculateInitialDelayMillis_whenTargetIsExactCurrentTime_schedules24HoursLater() {
        val now = ZonedDateTime.of(2026, 12, 14, 7, 0, 0, 0, manilaZone)
        val delayMillis = ReminderScheduler.calculateInitialDelayMillis(
            targetHour = 7,
            targetMinute = 0,
            now = now
        )
        assertEquals(TimeUnit.HOURS.toMillis(24), delayMillis)
    }
}
