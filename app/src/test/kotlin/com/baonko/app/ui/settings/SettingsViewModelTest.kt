package com.baonko.app.ui.settings

import androidx.lifecycle.ViewModelStore
import com.baonko.app.data.SettingsRepository
import com.baonko.app.model.AppColorPalette
import com.baonko.app.model.AppThemeMode
import com.baonko.app.model.MAX_CURRENCY_LENGTH
import com.baonko.app.model.MAX_USER_NAME_LENGTH
import com.baonko.app.model.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun updateUserNameAndCurrency_sanitizesNewlinesCapsLengthAndPreservesSurrogatePairs() = runTest {
        val repository = FakeSettingsRepository()
        val viewModel = SettingsViewModel(settingsRepository = repository)

        val collectJob = launch { viewModel.settings.collect {} }
        advanceUntilIdle()

        val longName = "Juan\nDela\rCruz" + "X".repeat(60)
        viewModel.updateUserName(longName)
        val longCurrency = "Pesos\nPHP" + "Y".repeat(30)
        viewModel.updateCurrency(longCurrency)
        advanceUntilIdle()

        val updated = viewModel.settings.value!!
        assertEquals(MAX_USER_NAME_LENGTH, updated.userName.length)
        assertTrue(!updated.userName.contains('\n'))
        assertTrue(!updated.userName.contains('\r'))

        assertEquals(MAX_CURRENCY_LENGTH, updated.currency.length)
        assertTrue(!updated.currency.contains('\n'))

        // Surrogate pair straddling the boundary must not leave an unpaired high surrogate
        viewModel.updateUserName("A".repeat(MAX_USER_NAME_LENGTH - 1) + "💰")
        viewModel.updateCurrency("B".repeat(MAX_CURRENCY_LENGTH - 1) + "💰")
        advanceUntilIdle()

        assertEquals("A".repeat(MAX_USER_NAME_LENGTH - 1), viewModel.settings.value!!.userName)
        assertEquals("B".repeat(MAX_CURRENCY_LENGTH - 1), viewModel.settings.value!!.currency)

        collectJob.cancel()
    }

    @Test
    fun updateThemeAndCarryOver_updatesSettings() = runTest {
        val repository = FakeSettingsRepository()
        val viewModel = SettingsViewModel(settingsRepository = repository)

        val collectJob = launch { viewModel.settings.collect {} }
        advanceUntilIdle()

        viewModel.updateThemeMode(AppThemeMode.DARK)
        viewModel.updateCarryOverLeftover(true)
        advanceUntilIdle()

        assertEquals(AppThemeMode.DARK, viewModel.settings.value!!.themeMode)
        assertTrue(viewModel.settings.value!!.carryOverLeftover)

        collectJob.cancel()
    }

    @Test
    fun updateReminderTime_clampsValuesUpdatesZoneSignatureAndInvokesCallback() = runTest {
        val repository = FakeSettingsRepository()
        var callbackHour: Int? = null
        var callbackMinute: Int? = null

        val viewModel = SettingsViewModel(
            settingsRepository = repository,
            onReminderTimeUpdated = { hour, minute ->
                callbackHour = hour
                callbackMinute = minute
            },
            zoneSignatureProvider = { "Asia/Manila|+08:00" }
        )

        val collectJob = launch { viewModel.settings.collect {} }
        advanceUntilIdle()

        viewModel.updateReminderTime(hour = 25, minute = -3)
        advanceUntilIdle()

        val loaded = viewModel.settings.value!!
        assertEquals(23, loaded.reminderHour)
        assertEquals(0, loaded.reminderMinute)
        assertEquals("Asia/Manila|+08:00", loaded.lastReminderZoneSignature)
        assertEquals(23, callbackHour)
        assertEquals(0, callbackMinute)

        collectJob.cancel()
    }

    @Test
    fun settings_remainsNullUntilFirstEmissionAndNeverLatchesDefaults() = runTest {
        val delayedFlow = MutableSharedFlow<UserSettings>(replay = 1)
        val repository = FakeSettingsRepository(customFlow = delayedFlow)
        val viewModel = SettingsViewModel(settingsRepository = repository)

        val collectJob = launch { viewModel.settings.collect {} }
        advanceUntilIdle()

        assertNull(viewModel.settings.value)

        val persisted = UserSettings(userName = "Maria", currency = "USD", reminderHour = 9)
        delayedFlow.emit(persisted)
        advanceUntilIdle()

        assertEquals(persisted, viewModel.settings.value)
        collectJob.cancel()
    }

    @Test
    fun updateReminderTime_completesOnPersistenceScopeAfterViewModelCleared() = runTest {
        val repository = FakeSettingsRepository(writeDelayMillis = 50L)
        val persistenceScope = CoroutineScope(SupervisorJob() + testDispatcher)
        var callbackHour: Int? = null
        var callbackMinute: Int? = null

        val viewModel = SettingsViewModel(
            settingsRepository = repository,
            onReminderTimeUpdated = { hour, minute ->
                callbackHour = hour
                callbackMinute = minute
            },
            zoneSignatureProvider = { "Asia/Manila|+08:00" },
            persistenceScope = persistenceScope
        )

        val store = ViewModelStore()
        store.put("settings", viewModel)

        viewModel.updateReminderTime(hour = 8, minute = 45)
        // Simulate immediately popping Settings before the DataStore write finishes
        store.clear()
        advanceUntilIdle()

        assertEquals(8, repository.currentState.reminderHour)
        assertEquals(45, repository.currentState.reminderMinute)
        assertEquals("Asia/Manila|+08:00", repository.currentState.lastReminderZoneSignature)
        assertEquals(8, callbackHour)
        assertEquals(45, callbackMinute)

        persistenceScope.cancel()
    }

    @Test
    fun updateCustomizationPreferences_updatesPaletteDynamicColorAndDisableAnimations() = runTest {
        val repository = FakeSettingsRepository()
        val viewModel = SettingsViewModel(settingsRepository = repository)

        val collectJob = launch { viewModel.settings.collect {} }
        advanceUntilIdle()

        viewModel.updateColorPalette(AppColorPalette.BERRY_PURPLE)
        viewModel.updateUseDynamicColor(true)
        viewModel.updateDisableAnimations(true)
        advanceUntilIdle()

        val updated = viewModel.settings.value!!
        assertEquals(AppColorPalette.BERRY_PURPLE, updated.colorPalette)
        assertTrue(updated.useDynamicColor)
        assertTrue(updated.disableAnimations)

        viewModel.updateUseDynamicColor(false)
        viewModel.updateDisableAnimations(false)
        advanceUntilIdle()

        val reverted = viewModel.settings.value!!
        assertEquals(AppColorPalette.BERRY_PURPLE, reverted.colorPalette)
        assertFalse(reverted.useDynamicColor)
        assertFalse(reverted.disableAnimations)

        collectJob.cancel()
    }

    @Test
    fun updateCustomizationPreferences_completesOnPersistenceScopeAfterViewModelCleared() = runTest {
        val repository = FakeSettingsRepository(writeDelayMillis = 50L)
        val persistenceScope = CoroutineScope(SupervisorJob() + testDispatcher)
        val viewModel = SettingsViewModel(
            settingsRepository = repository,
            persistenceScope = persistenceScope
        )

        val store = ViewModelStore()
        store.put("settings", viewModel)

        viewModel.updateColorPalette(AppColorPalette.SUNSET_AMBER)
        viewModel.updateUseDynamicColor(true)
        viewModel.updateDisableAnimations(true)
        store.clear()
        advanceUntilIdle()

        assertEquals(AppColorPalette.SUNSET_AMBER, repository.currentState.colorPalette)
        assertTrue(repository.currentState.useDynamicColor)
        assertTrue(repository.currentState.disableAnimations)

        persistenceScope.cancel()
    }
}

private class FakeSettingsRepository(
    customFlow: Flow<UserSettings>? = null,
    private val writeDelayMillis: Long = 0L
) : SettingsRepository {
    private val state = MutableStateFlow(UserSettings())
    val currentState: UserSettings
        get() = state.value

    override val settingsFlow: Flow<UserSettings> = customFlow ?: state

    override suspend fun updateUserName(name: String) {
        if (writeDelayMillis > 0L) delay(writeDelayMillis)
        state.value = state.value.copy(userName = name)
    }

    override suspend fun updateCurrency(currency: String) {
        if (writeDelayMillis > 0L) delay(writeDelayMillis)
        state.value = state.value.copy(currency = currency)
    }

    override suspend fun updateThemeMode(themeMode: AppThemeMode) {
        if (writeDelayMillis > 0L) delay(writeDelayMillis)
        state.value = state.value.copy(themeMode = themeMode)
    }

    override suspend fun updateColorPalette(palette: AppColorPalette) {
        if (writeDelayMillis > 0L) delay(writeDelayMillis)
        state.value = state.value.copy(colorPalette = palette)
    }

    override suspend fun updateUseDynamicColor(enabled: Boolean) {
        if (writeDelayMillis > 0L) delay(writeDelayMillis)
        state.value = state.value.copy(useDynamicColor = enabled)
    }

    override suspend fun updateDisableAnimations(disabled: Boolean) {
        if (writeDelayMillis > 0L) delay(writeDelayMillis)
        state.value = state.value.copy(disableAnimations = disabled)
    }

    override suspend fun updateReminderTime(hour: Int, minute: Int) {
        if (writeDelayMillis > 0L) delay(writeDelayMillis)
        state.value = state.value.copy(
            reminderHour = hour.coerceIn(0, 23),
            reminderMinute = minute.coerceIn(0, 59)
        )
    }

    override suspend fun updateReminderTimeAndZone(hour: Int, minute: Int, zoneSignature: String) {
        if (writeDelayMillis > 0L) delay(writeDelayMillis)
        state.value = state.value.copy(
            reminderHour = hour.coerceIn(0, 23),
            reminderMinute = minute.coerceIn(0, 59),
            lastReminderZoneSignature = zoneSignature
        )
    }

    override suspend fun updateCarryOverLeftover(carryOver: Boolean) {
        if (writeDelayMillis > 0L) delay(writeDelayMillis)
        state.value = state.value.copy(carryOverLeftover = carryOver)
    }

    override suspend fun markNotificationPermissionRequested() {
        if (writeDelayMillis > 0L) delay(writeDelayMillis)
        state.value = state.value.copy(hasRequestedNotificationPermission = true)
    }

    override suspend fun updateLastReminderZoneSignature(signature: String) {
        if (writeDelayMillis > 0L) delay(writeDelayMillis)
        state.value = state.value.copy(lastReminderZoneSignature = signature)
    }
}
