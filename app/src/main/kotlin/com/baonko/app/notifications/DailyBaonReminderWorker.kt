package com.baonko.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkerParameters
import com.baonko.app.data.BaonDatabase
import com.baonko.app.data.DataStoreSettingsRepository
import com.baonko.app.data.RoomBaonRepository
import com.baonko.app.data.todayDateKey
import com.baonko.app.model.BaonEntry
import com.baonko.app.model.UserSettings
import com.baonko.app.model.calculateBalance
import com.baonko.app.model.formatBaonAmount
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * WorkManager worker that reminds the user about their daily baon
 * and schedules the next day's reminder in the local timezone.
 */
class DailyBaonReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settingsRepository = DataStoreSettingsRepository.getInstance(applicationContext)
        val repository = RoomBaonRepository(
            BaonDatabase.getInstance(applicationContext).baonEntryDao()
        )
        val isTestReminder = inputData.getBoolean(ReminderScheduler.KEY_IS_TEST_REMINDER, false)

        return runReminderWork(
            isTestReminder = isTestReminder,
            runAttemptCount = runAttemptCount,
            loadSettings = { settingsRepository.settingsFlow.first() },
            loadTodayEntries = { carryOverLeftover, todayKey ->
                if (carryOverLeftover) {
                    repository.observeEntriesUpToDate(todayKey).first()
                } else {
                    repository.observeEntriesForDate(todayKey).first()
                }
            },
            showNotification = { userName, balanceText ->
                BaonNotificationHelper.showDailyReminderNotification(
                    context = applicationContext,
                    userName = userName,
                    balanceText = balanceText
                )
            },
            saveZoneSignature = { signature ->
                settingsRepository.updateLastReminderZoneSignature(signature)
            },
            pruneWork = {
                ReminderScheduler.pruneCompletedWork(applicationContext)
            },
            scheduleNextReminder = { hour, minute, policy, minimumDelayMillis ->
                ReminderScheduler.scheduleDailyReminder(
                    context = applicationContext,
                    hour = hour,
                    minute = minute,
                    policy = policy,
                    minimumDelayMillis = minimumDelayMillis
                )
            }
        )
    }

    companion object {
        internal const val MAX_RETRY_ATTEMPTS = 3

        internal suspend fun runReminderWork(
            isTestReminder: Boolean,
            runAttemptCount: Int,
            loadSettings: suspend () -> UserSettings,
            loadTodayEntries: suspend (carryOverLeftover: Boolean, todayKey: String) -> List<BaonEntry>,
            showNotification: (userName: String, balanceText: String) -> Unit,
            saveZoneSignature: suspend (signature: String) -> Unit,
            pruneWork: () -> Unit,
            scheduleNextReminder: (
                hour: Int,
                minute: Int,
                policy: ExistingWorkPolicy,
                minimumDelayMillis: Long
            ) -> Unit,
            todayKeyProvider: () -> String = ::todayDateKey,
            zoneSignatureProvider: () -> String = { ReminderScheduler.currentZoneSignature() }
        ): Result {
            val settings = try {
                val loaded = loadSettings()
                val todayKey = todayKeyProvider()
                val entries = loadTodayEntries(loaded.carryOverLeftover, todayKey)
                val balance = calculateBalance(entries)
                val balanceText = "${formatBaonAmount(balance)} ${loaded.displayCurrency}"

                showNotification(loaded.displayName, balanceText)
                loaded
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                return if (!isTestReminder && runAttemptCount < MAX_RETRY_ATTEMPTS) {
                    Result.retry()
                } else {
                    Result.failure()
                }
            }

            if (!isTestReminder) {
                try {
                    saveZoneSignature(zoneSignatureProvider())
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Best-effort: avoid retrying after the notification was already posted
                }

                try {
                    pruneWork()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Best-effort cleanup of completed WorkManager rows
                }

                try {
                    scheduleNextReminder(
                        settings.reminderHour,
                        settings.reminderMinute,
                        ExistingWorkPolicy.APPEND_OR_REPLACE,
                        TimeUnit.MINUTES.toMillis(1)
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Final non-retrying step so retries never chain duplicate BLOCKED nodes
                }
            }

            return Result.success()
        }
    }
}
