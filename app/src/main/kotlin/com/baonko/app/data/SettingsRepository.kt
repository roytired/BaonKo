package com.baonko.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.baonko.app.model.AppColorPalette
import com.baonko.app.model.AppThemeMode
import com.baonko.app.model.UserSettings
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

// Top-level singleton DataStore delegate for user settings
private val Context.baonSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "baonko_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

/**
 * Clean contract for reading and saving user settings offline.
 */
interface SettingsRepository {
    val settingsFlow: Flow<UserSettings>
    suspend fun updateUserName(name: String)
    suspend fun updateCurrency(currency: String)
    suspend fun updateThemeMode(themeMode: AppThemeMode)
    suspend fun updateColorPalette(palette: AppColorPalette)
    suspend fun updateUseDynamicColor(enabled: Boolean)
    suspend fun updateDisableAnimations(disabled: Boolean)
    suspend fun updateReminderTime(hour: Int, minute: Int)
    suspend fun updateReminderTimeAndZone(hour: Int, minute: Int, zoneSignature: String)
    suspend fun updateCarryOverLeftover(carryOver: Boolean)
    suspend fun markNotificationPermissionRequested()
    suspend fun updateLastReminderZoneSignature(signature: String)
}

/**
 * Offline implementation backed by Jetpack Preferences DataStore.
 */
class DataStoreSettingsRepository(
    context: Context
) : SettingsRepository {

    private val dataStore = context.applicationContext.baonSettingsDataStore

    @Volatile
    var lastKnownSettings: UserSettings? = null
        private set

    override val settingsFlow: Flow<UserSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserSettings(
                userName = prefs[KEY_USER_NAME] ?: "Juan",
                currency = prefs[KEY_CURRENCY] ?: "Pesos",
                themeMode = AppThemeMode.fromStoredName(prefs[KEY_THEME_MODE]),
                colorPalette = AppColorPalette.fromStoredName(prefs[KEY_COLOR_PALETTE]),
                useDynamicColor = prefs[KEY_USE_DYNAMIC_COLOR] ?: false,
                disableAnimations = prefs[KEY_DISABLE_ANIMATIONS] ?: false,
                reminderHour = (prefs[KEY_REMINDER_HOUR] ?: 7).coerceIn(0, 23),
                reminderMinute = (prefs[KEY_REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
                carryOverLeftover = prefs[KEY_CARRY_OVER_LEFTOVER] ?: false,
                hasRequestedNotificationPermission = prefs[KEY_HAS_REQUESTED_NOTIF_PERMISSION] ?: false,
                lastReminderZoneSignature = prefs[KEY_LAST_REMINDER_ZONE_SIGNATURE] ?: ""
            )
        }
        .onEach { loaded ->
            lastKnownSettings = loaded
        }

    override suspend fun updateUserName(name: String) {
        safeEdit { prefs ->
            prefs[KEY_USER_NAME] = name
        }
    }

    override suspend fun updateCurrency(currency: String) {
        safeEdit { prefs ->
            prefs[KEY_CURRENCY] = currency
        }
    }

    override suspend fun updateThemeMode(themeMode: AppThemeMode) {
        safeEdit { prefs ->
            prefs[KEY_THEME_MODE] = themeMode.name
        }
    }

    override suspend fun updateColorPalette(palette: AppColorPalette) {
        safeEdit { prefs ->
            prefs[KEY_COLOR_PALETTE] = palette.name
        }
    }

    override suspend fun updateUseDynamicColor(enabled: Boolean) {
        safeEdit { prefs ->
            prefs[KEY_USE_DYNAMIC_COLOR] = enabled
        }
    }

    override suspend fun updateDisableAnimations(disabled: Boolean) {
        safeEdit { prefs ->
            prefs[KEY_DISABLE_ANIMATIONS] = disabled
        }
    }

    override suspend fun updateReminderTime(hour: Int, minute: Int) {
        safeEdit { prefs ->
            prefs[KEY_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[KEY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    override suspend fun updateReminderTimeAndZone(hour: Int, minute: Int, zoneSignature: String) {
        safeEdit { prefs ->
            prefs[KEY_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[KEY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
            prefs[KEY_LAST_REMINDER_ZONE_SIGNATURE] = zoneSignature
        }
    }

    override suspend fun updateCarryOverLeftover(carryOver: Boolean) {
        safeEdit { prefs ->
            prefs[KEY_CARRY_OVER_LEFTOVER] = carryOver
        }
    }

    override suspend fun markNotificationPermissionRequested() {
        safeEdit { prefs ->
            prefs[KEY_HAS_REQUESTED_NOTIF_PERMISSION] = true
        }
    }

    override suspend fun updateLastReminderZoneSignature(signature: String) {
        safeEdit { prefs ->
            prefs[KEY_LAST_REMINDER_ZONE_SIGNATURE] = signature
        }
    }

    private suspend fun safeEdit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        try {
            dataStore.edit(block)
        } catch (_: IOException) {
            // Avoid crashing if disk storage is temporarily full or unreadable
        }
    }

    companion object {
        private val KEY_USER_NAME = stringPreferencesKey("user_name")
        private val KEY_CURRENCY = stringPreferencesKey("currency")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_COLOR_PALETTE = stringPreferencesKey("color_palette")
        private val KEY_USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        private val KEY_DISABLE_ANIMATIONS = booleanPreferencesKey("disable_animations")
        private val KEY_REMINDER_HOUR = intPreferencesKey("reminder_hour")
        private val KEY_REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        private val KEY_CARRY_OVER_LEFTOVER = booleanPreferencesKey("carry_over_leftover")
        private val KEY_HAS_REQUESTED_NOTIF_PERMISSION = booleanPreferencesKey("has_requested_notif_permission")
        private val KEY_LAST_REMINDER_ZONE_SIGNATURE = stringPreferencesKey("last_reminder_zone_signature")

        @Volatile
        private var INSTANCE: DataStoreSettingsRepository? = null

        fun getInstance(context: Context): DataStoreSettingsRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DataStoreSettingsRepository(context).also { INSTANCE = it }
            }
        }
    }
}
