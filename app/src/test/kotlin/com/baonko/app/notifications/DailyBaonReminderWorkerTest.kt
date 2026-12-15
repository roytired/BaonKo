package com.baonko.app.notifications

import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import com.baonko.app.model.BaonEntry
import com.baonko.app.model.UserSettings
import com.baonko.app.model.formatBaonAmount
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class DailyBaonReminderWorkerTest {

    @Test
    fun runReminderWork_dailyReminderSavesZonePrunesAndReschedulesLastWithAppendOrReplace() = runTest {
        val events = mutableListOf<String>()
        var scheduledPolicy: ExistingWorkPolicy? = null
        var scheduledMinDelay: Long? = null
        var scheduledHour: Int? = null
        var scheduledMinute: Int? = null

        val result = DailyBaonReminderWorker.runReminderWork(
            isTestReminder = false,
            runAttemptCount = 0,
            loadSettings = {
                UserSettings(
                    userName = "Ana",
                    currency = "Pesos",
                    reminderHour = 8,
                    reminderMinute = 15
                )
            },
            loadTodayEntries = { _, _ ->
                listOf(
                    BaonEntry(
                        id = 1L,
                        amount = 150.0,
                        note = "Baon",
                        isAddition = true,
                        timeLabel = "7:00 AM"
                    )
                )
            },
            showNotification = { userName, balanceText ->
                assertEquals("Ana", userName)
                assertEquals("150 Pesos", balanceText)
                events += "showNotification"
            },
            saveZoneSignature = { signature ->
                assertEquals("Asia/Manila|+08:00", signature)
                events += "saveZoneSignature"
            },
            pruneWork = {
                events += "pruneWork"
            },
            scheduleNextReminder = { hour, minute, policy, minDelay ->
                scheduledHour = hour
                scheduledMinute = minute
                scheduledPolicy = policy
                scheduledMinDelay = minDelay
                events += "scheduleNextReminder"
            },
            todayKeyProvider = { "2026-12-14" },
            zoneSignatureProvider = { "Asia/Manila|+08:00" }
        )

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(
            listOf("showNotification", "saveZoneSignature", "pruneWork", "scheduleNextReminder"),
            events
        )
        assertEquals(8, scheduledHour)
        assertEquals(15, scheduledMinute)
        assertEquals(ExistingWorkPolicy.APPEND_OR_REPLACE, scheduledPolicy)
        assertEquals(TimeUnit.MINUTES.toMillis(1), scheduledMinDelay)
    }

    @Test
    fun runReminderWork_testReminderDoesNotTouchScheduleAndNeverRetries() = runTest {
        var rescheduled = false
        var savedZone = false
        var pruned = false
        var notified = false

        val okResult = DailyBaonReminderWorker.runReminderWork(
            isTestReminder = true,
            runAttemptCount = 0,
            loadSettings = { UserSettings() },
            loadTodayEntries = { _, _ -> emptyList() },
            showNotification = { _, _ -> notified = true },
            saveZoneSignature = { savedZone = true },
            pruneWork = { pruned = true },
            scheduleNextReminder = { _, _, _, _ -> rescheduled = true }
        )

        assertEquals(ListenableWorker.Result.success(), okResult)
        assertEquals(true, notified)
        assertFalse(savedZone)
        assertFalse(pruned)
        assertFalse(rescheduled)

        val failResult = DailyBaonReminderWorker.runReminderWork(
            isTestReminder = true,
            runAttemptCount = 0,
            loadSettings = { error("Storage error") },
            loadTodayEntries = { _, _ -> emptyList() },
            showNotification = { _, _ -> },
            saveZoneSignature = {},
            pruneWork = {},
            scheduleNextReminder = { _, _, _, _ -> }
        )

        assertEquals(ListenableWorker.Result.failure(), failResult)
    }

    @Test
    fun runReminderWork_capsRetriesAtMaxAttemptCount() = runTest {
        var notificationCount = 0

        val retryResult = DailyBaonReminderWorker.runReminderWork(
            isTestReminder = false,
            runAttemptCount = DailyBaonReminderWorker.MAX_RETRY_ATTEMPTS - 1,
            loadSettings = { error("Transient failure") },
            loadTodayEntries = { _, _ -> emptyList() },
            showNotification = { _, _ -> notificationCount++ },
            saveZoneSignature = {},
            pruneWork = {},
            scheduleNextReminder = { _, _, _, _ -> }
        )
        assertEquals(ListenableWorker.Result.retry(), retryResult)

        val failureResult = DailyBaonReminderWorker.runReminderWork(
            isTestReminder = false,
            runAttemptCount = DailyBaonReminderWorker.MAX_RETRY_ATTEMPTS,
            loadSettings = { error("Permanent failure") },
            loadTodayEntries = { _, _ -> emptyList() },
            showNotification = { _, _ -> notificationCount++ },
            saveZoneSignature = {},
            pruneWork = {},
            scheduleNextReminder = { _, _, _, _ -> }
        )
        assertEquals(ListenableWorker.Result.failure(), failureResult)
        assertEquals(0, notificationCount)
    }

    @Test
    fun runReminderWork_doesNotRetryOrDoubleNotifyIfPostNotificationStepFails() = runTest {
        var notificationCount = 0

        val result = DailyBaonReminderWorker.runReminderWork(
            isTestReminder = false,
            runAttemptCount = 0,
            loadSettings = { UserSettings() },
            loadTodayEntries = { _, _ -> emptyList() },
            showNotification = { _, _ -> notificationCount++ },
            saveZoneSignature = { error("Disk full") },
            pruneWork = { error("Prune failed") },
            scheduleNextReminder = { _, _, _, _ -> error("Enqueue failed") }
        )

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(1, notificationCount)
    }

    @Test
    fun runReminderWork_carryOverAndNegativeBalanceFormatExpectedNotification() = runTest {
        var passedCarryOver = false
        var observedBalanceText: String? = null

        val result = DailyBaonReminderWorker.runReminderWork(
            isTestReminder = false,
            runAttemptCount = 0,
            loadSettings = {
                UserSettings(
                    userName = "Ana",
                    currency = "Pesos",
                    carryOverLeftover = true
                )
            },
            loadTodayEntries = { carryOverLeftover, _ ->
                passedCarryOver = carryOverLeftover
                listOf(
                    BaonEntry(
                        id = 1L,
                        amount = 20.5,
                        note = "Overspend",
                        isAddition = false,
                        timeLabel = "9:00 AM"
                    )
                )
            },
            showNotification = { _, balanceText ->
                observedBalanceText = balanceText
            },
            saveZoneSignature = {},
            pruneWork = {},
            scheduleNextReminder = { _, _, _, _ -> }
        )

        assertEquals(ListenableWorker.Result.success(), result)
        assertTrue(passedCarryOver)
        assertEquals("${formatBaonAmount(-20.5)} Pesos", observedBalanceText)

        var wholeNegativeText: String? = null
        DailyBaonReminderWorker.runReminderWork(
            isTestReminder = true,
            runAttemptCount = 0,
            loadSettings = { UserSettings(currency = "Pesos") },
            loadTodayEntries = { _, _ ->
                listOf(
                    BaonEntry(
                        id = 2L,
                        amount = 25.0,
                        note = "Snack",
                        isAddition = false,
                        timeLabel = "10:00 AM"
                    )
                )
            },
            showNotification = { _, balanceText -> wholeNegativeText = balanceText },
            saveZoneSignature = {},
            pruneWork = {},
            scheduleNextReminder = { _, _, _, _ -> }
        )
        assertEquals("-25 Pesos", wholeNegativeText)
    }

    @Test
    fun runReminderWork_rethrowsCancellationExceptionDuringLoadAndPostSteps() = runTest {
        try {
            DailyBaonReminderWorker.runReminderWork(
                isTestReminder = false,
                runAttemptCount = 0,
                loadSettings = { throw CancellationException("Cancelled load") },
                loadTodayEntries = { _, _ -> emptyList() },
                showNotification = { _, _ -> },
                saveZoneSignature = {},
                pruneWork = {},
                scheduleNextReminder = { _, _, _, _ -> }
            )
            fail("Expected CancellationException from loadSettings to propagate")
        } catch (_: CancellationException) {
            // Expected
        }

        try {
            DailyBaonReminderWorker.runReminderWork(
                isTestReminder = false,
                runAttemptCount = 0,
                loadSettings = { UserSettings() },
                loadTodayEntries = { _, _ -> emptyList() },
                showNotification = { _, _ -> },
                saveZoneSignature = { throw CancellationException("Cancelled save") },
                pruneWork = {},
                scheduleNextReminder = { _, _, _, _ -> }
            )
            fail("Expected CancellationException from saveZoneSignature to propagate")
        } catch (_: CancellationException) {
            // Expected
        }
    }
}
