package com.baonko.app

import android.Manifest
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.work.ExistingWorkPolicy
import com.baonko.app.data.DataStoreSettingsRepository
import com.baonko.app.model.AppThemeMode
import com.baonko.app.model.areAppAnimationsEnabled
import com.baonko.app.notifications.BaonNotificationHelper
import com.baonko.app.notifications.ReminderScheduler
import com.baonko.app.ui.theme.BaonKoTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var settingsRepository: DataStoreSettingsRepository
    private var timezoneSyncJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        settingsRepository = DataStoreSettingsRepository.getInstance(applicationContext)

        // Ensure the notification channel exists on startup
        BaonNotificationHelper.ensureChannelExists(applicationContext)

        enableEdgeToEdge()
        setContent {
            // Prompt once on startup for notification permission (Android 13+ / API 33+)
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { /* Permission granted or denied; WorkManager checks safely before posting */ }

            val settingsState by settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = settingsRepository.lastKnownSettings
            )
            var systemAnimationsDisabled by remember {
                mutableStateOf(isSystemAnimationsDisabled(this@MainActivity))
            }

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                systemAnimationsDisabled = isSystemAnimationsDisabled(this@MainActivity)
            }

            val loadedSettings = settingsState
            if (loadedSettings != null) {
                val useDarkTheme = when (loadedSettings.themeMode) {
                    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                    AppThemeMode.LIGHT -> false
                    AppThemeMode.DARK -> true
                }

                LaunchedEffect(useDarkTheme) {
                    val lightBarDarkScrim = AndroidColor.argb(0x80, 0x1b, 0x1b, 0x1b)
                    enableEdgeToEdge(
                        statusBarStyle = if (useDarkTheme) {
                            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(AndroidColor.TRANSPARENT, lightBarDarkScrim)
                        },
                        navigationBarStyle = if (useDarkTheme) {
                            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(AndroidColor.TRANSPARENT, lightBarDarkScrim)
                        }
                    )
                }

                var hasTriggeredPermissionPrompt by rememberSaveable { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    if (
                        !hasTriggeredPermissionPrompt &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !loadedSettings.hasRequestedNotificationPermission &&
                        !BaonNotificationHelper.hasNotificationPermission(this@MainActivity)
                    ) {
                        hasTriggeredPermissionPrompt = true
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        lifecycleScope.launch {
                            settingsRepository.markNotificationPermissionRequested()
                        }
                    }
                }

                val animationsEnabled = areAppAnimationsEnabled(
                    disableAnimations = loadedSettings.disableAnimations,
                    systemAnimationsDisabled = systemAnimationsDisabled
                )

                BaonKoTheme(
                    darkTheme = useDarkTheme,
                    colorPalette = loadedSettings.colorPalette,
                    dynamicColor = loadedSettings.useDynamicColor,
                    animationsEnabled = animationsEnabled
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        MainNavigation()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        syncDailyReminderForCurrentTimezone()
    }

    private fun syncDailyReminderForCurrentTimezone() {
        if (timezoneSyncJob?.isActive == true) return
        timezoneSyncJob = lifecycleScope.launch {
            try {
                val savedSettings = settingsRepository.settingsFlow.first()
                val currentZoneSignature = ReminderScheduler.currentZoneSignature()
                if (savedSettings.lastReminderZoneSignature != currentZoneSignature) {
                    ReminderScheduler.scheduleDailyReminder(
                        context = applicationContext,
                        hour = savedSettings.reminderHour,
                        minute = savedSettings.reminderMinute,
                        policy = ExistingWorkPolicy.REPLACE
                    )
                    settingsRepository.updateLastReminderZoneSignature(currentZoneSignature)
                } else {
                    ReminderScheduler.scheduleDailyReminder(
                        context = applicationContext,
                        hour = savedSettings.reminderHour,
                        minute = savedSettings.reminderMinute,
                        policy = ExistingWorkPolicy.KEEP
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Avoid crashing if settings or WorkManager encounter transient errors
            }
        }
    }
}

/**
 * Returns true when Android's system-wide "Remove animations" accessibility setting is enabled.
 */
fun isSystemAnimationsDisabled(context: Context): Boolean {
    return try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    } catch (_: Exception) {
        false
    }
}
