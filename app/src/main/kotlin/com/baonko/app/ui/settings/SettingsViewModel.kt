package com.baonko.app.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import com.baonko.app.data.DataStoreSettingsRepository
import com.baonko.app.data.SettingsRepository
import com.baonko.app.model.AppThemeMode
import com.baonko.app.model.MAX_CURRENCY_LENGTH
import com.baonko.app.model.MAX_USER_NAME_LENGTH
import com.baonko.app.model.UserSettings
import com.baonko.app.notifications.ReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Connects SettingsScreen to DataStore via SettingsRepository and updates WorkManager reminders.
 */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val onReminderTimeUpdated: (hour: Int, minute: Int) -> Unit = { _, _ -> },
    private val zoneSignatureProvider: () -> String = { ReminderScheduler.currentZoneSignature() }
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    val isSettingsLoaded: StateFlow<Boolean> = settingsRepository.settingsFlow
        .map { true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    fun updateUserName(name: String) {
        val sanitized = name
            .replace('\r', ' ')
            .replace('\n', ' ')
            .take(MAX_USER_NAME_LENGTH)
        launchSafe {
            settingsRepository.updateUserName(sanitized)
        }
    }

    fun updateCurrency(currency: String) {
        val sanitized = currency
            .replace('\r', ' ')
            .replace('\n', ' ')
            .take(MAX_CURRENCY_LENGTH)
        launchSafe {
            settingsRepository.updateCurrency(sanitized)
        }
    }

    fun updateThemeMode(themeMode: AppThemeMode) {
        launchSafe {
            settingsRepository.updateThemeMode(themeMode)
        }
    }

    fun updateReminderTime(hour: Int, minute: Int) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        launchSafe {
            settingsRepository.updateReminderTime(safeHour, safeMinute)
            settingsRepository.updateLastReminderZoneSignature(zoneSignatureProvider())
            onReminderTimeUpdated(safeHour, safeMinute)
        }
    }

    fun updateCarryOverLeftover(carryOver: Boolean) {
        launchSafe {
            settingsRepository.updateCarryOverLeftover(carryOver)
        }
    }

    private fun launchSafe(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep UI responsive if preferences storage write fails
            }
        }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            val repository = DataStoreSettingsRepository.getInstance(appContext)
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(
                        settingsRepository = repository,
                        onReminderTimeUpdated = { hour, minute ->
                            ReminderScheduler.scheduleDailyReminder(
                                context = appContext,
                                hour = hour,
                                minute = minute,
                                policy = ExistingWorkPolicy.REPLACE
                            )
                        }
                    ) as T
                }
            }
        }
    }
}
