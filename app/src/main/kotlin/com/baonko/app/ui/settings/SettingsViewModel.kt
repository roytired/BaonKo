package com.baonko.app.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingPeriodicWorkPolicy
import com.baonko.app.data.DataStoreSettingsRepository
import com.baonko.app.data.SettingsRepository
import com.baonko.app.model.AppThemeMode
import com.baonko.app.model.UserSettings
import com.baonko.app.notifications.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Connects SettingsScreen to DataStore via SettingsRepository and updates WorkManager reminders.
 */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val onReminderTimeUpdated: (hour: Int, minute: Int) -> Unit = { _, _ -> }
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    fun updateUserName(name: String) {
        viewModelScope.launch {
            settingsRepository.updateUserName(name)
        }
    }

    fun updateCurrency(currency: String) {
        viewModelScope.launch {
            settingsRepository.updateCurrency(currency)
        }
    }

    fun updateThemeMode(themeMode: AppThemeMode) {
        viewModelScope.launch {
            settingsRepository.updateThemeMode(themeMode)
        }
    }

    fun updateReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.updateReminderTime(hour, minute)
            onReminderTimeUpdated(hour, minute)
        }
    }

    fun updateCarryOverLeftover(carryOver: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateCarryOverLeftover(carryOver)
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
                                policy = ExistingPeriodicWorkPolicy.UPDATE
                            )
                        }
                    ) as T
                }
            }
        }
    }
}
