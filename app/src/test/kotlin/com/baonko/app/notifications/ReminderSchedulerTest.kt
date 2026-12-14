package com.baonko.app.notifications

import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderSchedulerTest {

    private val manilaZone = ZoneId.of("Asia/Manila")
    private val newYorkZone = ZoneId.of("America/New_York")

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

    @Test
    fun calculateInitialDelayMillis_respectsMinimumDelayMillis() {
        val now = ZonedDateTime.of(2026, 12, 14, 6, 59, 55, 0, manilaZone)
        val delayMillis = ReminderScheduler.calculateInitialDelayMillis(
            targetHour = 7,
            targetMinute = 0,
            now = now,
            minimumDelayMillis = TimeUnit.MINUTES.toMillis(1)
        )
        assertEquals(TimeUnit.HOURS.toMillis(24) + TimeUnit.SECONDS.toMillis(5), delayMillis)
    }

    @Test
    fun calculateInitialDelayMillis_handlesDstSpringForwardAndFallBack() {
        // 2026-03-08 is DST spring-forward in America/New_York (23-hour day)
        val springNow = ZonedDateTime.of(2026, 3, 7, 7, 0, 0, 0, newYorkZone)
        val springDelay = ReminderScheduler.calculateInitialDelayMillis(
            targetHour = 7,
            targetMinute = 0,
            now = springNow
        )
        assertEquals(TimeUnit.HOURS.toMillis(23), springDelay)

        // 2026-11-01 is DST fall-back in America/New_York (25-hour day)
        val fallNow = ZonedDateTime.of(2026, 10, 31, 7, 0, 0, 0, newYorkZone)
        val fallDelay = ReminderScheduler.calculateInitialDelayMillis(
            targetHour = 7,
            targetMinute = 0,
            now = fallNow
        )
        assertEquals(TimeUnit.HOURS.toMillis(25), fallDelay)
    }

    @Test
    fun calculateInitialDelayMillis_handlesDstSpringForwardGapWithoutNextDayDrift() {
        // On 2026-03-08 in America/New_York, 02:30 jumps to 03:30-04:00.
        // Next day's reminder must still return to 02:30-04:00 (23h later), not drift to 03:30.
        val afterSpringGap = ZonedDateTime.of(2026, 3, 8, 3, 30, 0, 0, newYorkZone)
        val delayMillis = ReminderScheduler.calculateInitialDelayMillis(
            targetHour = 2,
            targetMinute = 30,
            now = afterSpringGap,
            minimumDelayMillis = TimeUnit.MINUTES.toMillis(1)
        )
        assertEquals(TimeUnit.HOURS.toMillis(23), delayMillis)
    }

    @Test
    fun calculateInitialDelayMillis_handlesDstFallBackOverlapWithoutDoubleFire() {
        // Before overlap: schedules first 01:30-04:00 (1 hour later)
        val beforeOverlap = ZonedDateTime.of(2026, 11, 1, 0, 30, 0, 0, newYorkZone)
        val sameDayDelay = ReminderScheduler.calculateInitialDelayMillis(
            targetHour = 1,
            targetMinute = 30,
            now = beforeOverlap
        )
        assertEquals(TimeUnit.HOURS.toMillis(1), sameDayDelay)

        // At first 01:30-04:00: schedules next day's 01:30-05:00 (25 hours later)
        val atFirstOverlap = ZonedDateTime.of(2026, 11, 1, 1, 30, 0, 0, newYorkZone)
        val nextDayDelay = ReminderScheduler.calculateInitialDelayMillis(
            targetHour = 1,
            targetMinute = 30,
            now = atFirstOverlap,
            minimumDelayMillis = TimeUnit.MINUTES.toMillis(1)
        )
        assertEquals(TimeUnit.HOURS.toMillis(25), nextDayDelay)
    }

    @Test
    fun currentZoneSignature_includesZoneIdAndChangesAcrossDst() {
        val winter = ZonedDateTime.of(2026, 1, 15, 7, 0, 0, 0, newYorkZone)
        val summer = ZonedDateTime.of(2026, 6, 15, 7, 0, 0, 0, newYorkZone)
        assertEquals("America/New_York|-05:00", ReminderScheduler.currentZoneSignature(winter))
        assertEquals("America/New_York|-04:00", ReminderScheduler.currentZoneSignature(summer))
    }
}
