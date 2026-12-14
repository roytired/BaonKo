package com.baonko.app.ui.settings

import android.Manifest
import android.content.res.Configuration
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.baonko.app.model.AppThemeMode
import com.baonko.app.model.MAX_CURRENCY_LENGTH
import com.baonko.app.model.MAX_USER_NAME_LENGTH
import com.baonko.app.model.UserSettings
import com.baonko.app.model.takeSafeChars
import com.baonko.app.notifications.BaonNotificationHelper
import com.baonko.app.notifications.ReminderScheduler
import com.baonko.app.ui.theme.BaonKoTheme
import java.time.ZoneId
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val currencyPresets = listOf("Pesos", "USD", "EUR", "Yen")

@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.provideFactory(LocalContext.current)
    )
) {
    val context = LocalContext.current
    val settingsState by viewModel.settings.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var activeSnackbarJob by remember { mutableStateOf<Job?>(null) }
    var lastTestTriggerMs by remember { mutableLongStateOf(0L) }
    var currentZoneId by remember { mutableStateOf(ZoneId.systemDefault().id) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        currentZoneId = ZoneId.systemDefault().id
    }

    val showNotificationsDisabledSnackbar: () -> Unit = {
        activeSnackbarJob?.cancel()
        snackbarHostState.currentSnackbarData?.dismiss()
        activeSnackbarJob = coroutineScope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Notifications are off",
                actionLabel = "Settings",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                BaonNotificationHelper.openNotificationSettings(context)
            }
        }
    }

    val sendTestAndNotify: () -> Unit = {
        val nowMs = SystemClock.elapsedRealtime()
        if (nowMs - lastTestTriggerMs >= 1_000L) {
            lastTestTriggerMs = nowMs
            ReminderScheduler.triggerTestReminderNow(context)
            activeSnackbarJob?.cancel()
            snackbarHostState.currentSnackbarData?.dismiss()
            activeSnackbarJob = coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    message = "Test notification sent",
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && BaonNotificationHelper.canPostNotifications(context)) {
            sendTestAndNotify()
        } else {
            showNotificationsDisabledSnackbar()
        }
    }

    val loadedSettings = settingsState
    if (loadedSettings == null) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                SettingsTopAppBar(onBackClick = onBackClick)
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }
        return
    }

    SettingsScreenContent(
        settings = loadedSettings,
        onBackClick = onBackClick,
        onUserNameChange = viewModel::updateUserName,
        onCurrencyChange = viewModel::updateCurrency,
        onThemeModeChange = viewModel::updateThemeMode,
        onReminderTimeChange = viewModel::updateReminderTime,
        onCarryOverChange = viewModel::updateCarryOverLeftover,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
        onSendTestNotificationClick = {
            if (BaonNotificationHelper.canPostNotifications(context)) {
                sendTestAndNotify()
            } else if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !BaonNotificationHelper.hasNotificationPermission(context)
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                showNotificationsDisabledSnackbar()
            }
        },
        zoneIdLabel = currentZoneId
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreenContent(
    settings: UserSettings,
    onBackClick: () -> Unit,
    onUserNameChange: (String) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onReminderTimeChange: (hour: Int, minute: Int) -> Unit,
    onCarryOverChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onSendTestNotificationClick: () -> Unit = {},
    zoneIdLabel: String = ZoneId.systemDefault().id
) {
    // Initialize local text fields from loaded DataStore settings so async writes never overwrite active typing
    var nameInput by rememberSaveable { mutableStateOf(settings.userName) }
    var currencyInput by rememberSaveable { mutableStateOf(settings.currency) }
    var showTimePickerDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            SettingsTopAppBar(onBackClick = onBackClick)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Profile & Currency
            SettingsSectionCard(title = "Profile & Currency") {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { updated ->
                        val sanitized = takeSafeChars(
                            updated
                                .replace('\r', ' ')
                                .replace('\n', ' '),
                            MAX_USER_NAME_LENGTH
                        )
                        nameInput = sanitized
                        onUserNameChange(sanitized)
                    },
                    label = { Text("Your Name") },
                    placeholder = { Text("e.g. Juan") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = currencyInput,
                    onValueChange = { updated ->
                        val sanitized = takeSafeChars(
                            updated
                                .replace('\r', ' ')
                                .replace('\n', ' '),
                            MAX_CURRENCY_LENGTH
                        )
                        currencyInput = sanitized
                        onCurrencyChange(sanitized)
                    },
                    label = { Text("Currency Label") },
                    placeholder = { Text("e.g. Pesos, USD") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    currencyPresets.forEach { preset ->
                        FilterChip(
                            selected = currencyInput.equals(preset, ignoreCase = true),
                            onClick = {
                                currencyInput = preset
                                onCurrencyChange(preset)
                            },
                            label = { Text(preset) }
                        )
                    }
                }
            }

            // 2. Leftover Baon Behavior
            SettingsSectionCard(title = "Daily Baon Behavior") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Carry over leftover baon",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (settings.carryOverLeftover) {
                                "Carry over: unspent baon from previous days stays in your balance."
                            } else {
                                "Reset daily: each new day starts fresh with today's entries only."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.carryOverLeftover,
                        onCheckedChange = onCarryOverChange
                    )
                }
            }

            // 3. App Theme
            SettingsSectionCard(title = "Appearance") {
                Text(
                    text = "App Theme",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AppThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = AppThemeMode.entries.size
                            ),
                            selected = settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) }
                        ) {
                            Text(
                                text = mode.label,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4. Daily Reminder Time
            SettingsSectionCard(title = "Daily Reminder") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.formattedReminderTime,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Every 24 hours ($zoneIdLabel)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    FilledTonalButton(onClick = { showTimePickerDialog = true }) {
                        Text("Change")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(onClick = onSendTestNotificationClick) {
                    Text("Send Test Notification")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showTimePickerDialog) {
        ReminderTimePickerDialog(
            initialHour = settings.reminderHour,
            initialMinute = settings.reminderMinute,
            onDismiss = { showTimePickerDialog = false },
            onConfirm = { hour, minute ->
                onReminderTimeChange(hour, minute)
                showTimePickerDialog = false
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val containerHeightDp = with(density) { containerSize.height.toDp() }
    val containerWidthDp = with(density) { containerSize.width.toDp() }
    val useCompactInput =
        containerHeightDp < 500.dp || containerWidthDp < 360.dp || density.fontScale >= 1.4f

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose Reminder Time") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (useCompactInput) {
                    TimeInput(state = timePickerState)
                } else {
                    TimePicker(state = timePickerState)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(timePickerState.hour, timePickerState.minute) }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsTopAppBar(
    onBackClick: () -> Unit
) {
    TopAppBar(
        title = {
            Text(
                text = "Settings",
                fontWeight = FontWeight.Bold
            )
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

@Preview(
    name = "Settings Light",
    showBackground = true,
    showSystemUi = true
)
@Composable
fun SettingsScreenPreview() {
    BaonKoTheme(darkTheme = false) {
        SettingsScreenContent(
            settings = UserSettings(
                userName = "Juan",
                currency = "Pesos",
                themeMode = AppThemeMode.SYSTEM,
                reminderHour = 7,
                reminderMinute = 30,
                carryOverLeftover = false
            ),
            onBackClick = {},
            onUserNameChange = {},
            onCurrencyChange = {},
            onThemeModeChange = {},
            onReminderTimeChange = { _, _ -> },
            onCarryOverChange = {}
        )
    }
}

@Preview(
    name = "Settings Dark",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun SettingsScreenDarkPreview() {
    BaonKoTheme(darkTheme = true) {
        SettingsScreenContent(
            settings = UserSettings(
                userName = "Juan",
                currency = "Pesos",
                themeMode = AppThemeMode.DARK,
                reminderHour = 19,
                reminderMinute = 0,
                carryOverLeftover = true
            ),
            onBackClick = {},
            onUserNameChange = {},
            onCurrencyChange = {},
            onThemeModeChange = {},
            onReminderTimeChange = { _, _ -> },
            onCarryOverChange = {}
        )
    }
}
