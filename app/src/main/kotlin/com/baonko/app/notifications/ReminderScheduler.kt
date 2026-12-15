package com.baonko.app.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Schedules a once-per-day reminder in the device's local timezone using self-rescheduling
 * WorkManager requests so time edits, DST transitions, and timezone changes apply reliably.
 */
object ReminderScheduler {

    const val UNIQUE_WORK_NAME = "baonko_daily_reminder_work"
    const val UNIQUE_TEST_WORK_NAME = "baonko_test_reminder_work"
    const val KEY_IS_TEST_REMINDER = "is_test_reminder"

    /**
     * Returns a signature identifying the current timezone and UTC offset (for DST/travel checks).
     */
    fun currentZoneSignature(
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())
    ): String = "${now.zone.id}|${now.offset.id}"

    /**
     * Computes milliseconds until the next occurrence of [targetHour]:[targetMinute]
     * in the given local [now] timezone that is strictly further out than [minimumDelayMillis].
     */
    fun calculateInitialDelayMillis(
        targetHour: Int,
        targetMinute: Int,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault()),
        minimumDelayMillis: Long = 0L
    ): Long {
        val safeHour = targetHour.coerceIn(0, 23)
        val safeMinute = targetMinute.coerceIn(0, 59)
        val targetTime = LocalTime.of(safeHour, safeMinute)

        var candidateDate = now.toLocalDate()
        var nextTrigger = ZonedDateTime.of(candidateDate, targetTime, now.zone)

        while (Duration.between(now, nextTrigger).toMillis() <= minimumDelayMillis) {
            candidateDate = candidateDate.plusDays(1)
            nextTrigger = ZonedDateTime.of(candidateDate, targetTime, now.zone)
        }

        return Duration.between(now, nextTrigger).toMillis()
    }

    /**
     * Enqueues (or replaces) a unique OneTimeWorkRequest for the next local reminder time.
     * When the worker completes, it schedules the next day's reminder automatically.
     */
    fun scheduleDailyReminder(
        context: Context,
        hour: Int,
        minute: Int,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
        minimumDelayMillis: Long = 0L
    ) {
        val initialDelayMillis = calculateInitialDelayMillis(
            targetHour = hour,
            targetMinute = minute,
            minimumDelayMillis = minimumDelayMillis
        )

        val request = OneTimeWorkRequestBuilder<DailyBaonReminderWorker>()
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(KEY_IS_TEST_REMINDER to false))
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            policy,
            request
        )
    }

    /**
     * Runs the reminder worker once immediately so the user can test notifications anytime.
     */
    fun triggerTestReminderNow(context: Context) {
        val testRequest = OneTimeWorkRequestBuilder<DailyBaonReminderWorker>()
            .setInputData(workDataOf(KEY_IS_TEST_REMINDER to true))
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            UNIQUE_TEST_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            testRequest
        )
    }

    /**
     * Removes finished/cancelled WorkManager records so daily history does not grow indefinitely.
     */
    fun pruneCompletedWork(context: Context) {
        WorkManager.getInstance(context.applicationContext).pruneWork()
    }
}
