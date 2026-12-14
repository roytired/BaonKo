package com.baonko.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.baonko.app.data.BaonDatabase
import com.baonko.app.data.DataStoreSettingsRepository
import com.baonko.app.data.RoomBaonRepository
import com.baonko.app.data.todayDateKey
import com.baonko.app.model.calculateBalance
import com.baonko.app.model.formatBaonAmount
import kotlinx.coroutines.flow.first

/**
 * WorkManager worker that runs once every 24 hours to remind the user about their daily baon.
 */
class DailyBaonReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settings = DataStoreSettingsRepository
            .getInstance(applicationContext)
            .settingsFlow
            .first()

        val repository = RoomBaonRepository(
            BaonDatabase.getInstance(applicationContext).baonEntryDao()
        )

        val entries = if (settings.carryOverLeftover) {
            repository.observeAllEntries().first()
        } else {
            repository.observeEntriesForDate(todayDateKey()).first()
        }

        val balance = calculateBalance(entries)
        val balanceText = "${formatBaonAmount(balance)} ${settings.displayCurrency}"

        BaonNotificationHelper.showDailyReminderNotification(
            context = applicationContext,
            userName = settings.displayName,
            balanceText = balanceText
        )

        return Result.success()
    }
}
