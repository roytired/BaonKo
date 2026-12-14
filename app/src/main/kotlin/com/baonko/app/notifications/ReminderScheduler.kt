package com.baonko.app.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Schedules a once-per-24-hour reminder in the device's local timezone using WorkManager.
 */
object ReminderScheduler {

    const val UNIQUE_WORK_NAME = "baonko_daily_reminder_work"

    /**
     * Computes milliseconds until the next occurrence of [targetHour]:[targetMinute]
     * in the given local [now] timezone. If that time has already passed today,
     * schedules for tomorrow at the same local time.
     */
    fun calculateInitialDelayMillis(
        targetHour: Int,
        targetMinute: Int,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())
    ): Long {
        val safeHour = targetHour.coerceIn(0, 23)
        val safeMinute = targetMinute.coerceIn(0, 59)

        var nextTrigger = now
            .withHour(safeHour)
            .withMinute(safeMinute)
            .withSecond(0)
            .withNano(0)

        if (!nextTrigger.isAfter(now)) {
            nextTrigger = nextTrigger.plusDays(1)
        }

        return Duration.between(now, nextTrigger).toMillis()
    }

    /**
     * Enqueues (or updates) a unique periodic WorkManager task repeating every 24 hours.
     */
    fun scheduleDailyReminder(
        context: Context,
        hour: Int,
        minute: Int,
        policy: ExistingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.UPDATE
    ) {
        val initialDelayMillis = calculateInitialDelayMillis(
            targetHour = hour,
            targetMinute = minute
        )

        val request = PeriodicWorkRequestBuilder<DailyBaonReminderWorker>(
            repeatInterval = 24L,
            repeatIntervalTimeUnit = TimeUnit.HOURS
        )
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            policy,
            request
        )
    }

    /**
     * Runs the reminder worker once immediately so the user can test notifications anytime.
     */
    fun triggerTestReminderNow(context: Context) {
        val testRequest = OneTimeWorkRequestBuilder<DailyBaonReminderWorker>().build()
        WorkManager.getInstance(context.applicationContext).enqueue(testRequest)
    }
}
