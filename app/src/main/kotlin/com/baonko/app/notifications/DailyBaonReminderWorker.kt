package com.baonko.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkerParameters
import com.baonko.app.data.BaonDatabase
import com.baonko.app.data.DataStoreSettingsRepository
import com.baonko.app.data.RoomBaonRepository
import com.baonko.app.data.todayDateKey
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
        return try {
            val settingsRepository = DataStoreSettingsRepository.getInstance(applicationContext)
            val settings = settingsRepository.settingsFlow.first()

            val repository = RoomBaonRepository(
                BaonDatabase.getInstance(applicationContext).baonEntryDao()
            )

            val todayKey = todayDateKey()
            val entries = if (settings.carryOverLeftover) {
                repository.observeEntriesUpToDate(todayKey).first()
            } else {
                repository.observeEntriesForDate(todayKey).first()
            }

            val balance = calculateBalance(entries)
            val balanceText = "${formatBaonAmount(balance)} ${settings.displayCurrency}"

            BaonNotificationHelper.showDailyReminderNotification(
                context = applicationContext,
                userName = settings.displayName,
                balanceText = balanceText
            )

            val isTestReminder = inputData.getBoolean(ReminderScheduler.KEY_IS_TEST_REMINDER, false)
            if (!isTestReminder) {
                ReminderScheduler.scheduleDailyReminder(
                    context = applicationContext,
                    hour = settings.reminderHour,
                    minute = settings.reminderMinute,
                    policy = ExistingWorkPolicy.REPLACE,
                    minimumDelayMillis = TimeUnit.MINUTES.toMillis(1)
                )
                settingsRepository.updateLastReminderZoneSignature(
                    ReminderScheduler.currentZoneSignature()
                )
            }

            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
