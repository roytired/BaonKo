package com.baonko.app.ui.settings

import com.baonko.app.data.SettingsRepository
import com.baonko.app.model.AppThemeMode
import com.baonko.app.model.MAX_CURRENCY_LENGTH
import com.baonko.app.model.MAX_USER_NAME_LENGTH
import com.baonko.app.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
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
    fun updateUserNameAndCurrency_sanitizesNewlinesAndCapsLength() = runTest {
        val repository = FakeSettingsRepository()
        val viewModel = SettingsViewModel(settingsRepository = repository)

        val collectJob = launch { viewModel.settings.collect {} }
        val loadedJob = launch { viewModel.isSettingsLoaded.collect {} }
        advanceUntilIdle()

        assertTrue(viewModel.isSettingsLoaded.value)

        val longName = "Juan\nDela\rCruz" + "X".repeat(60)
        viewModel.updateUserName(longName)
        val longCurrency = "Pesos\nPHP" + "Y".repeat(30)
        viewModel.updateCurrency(longCurrency)
        advanceUntilIdle()

        assertEquals(MAX_USER_NAME_LENGTH, viewModel.settings.value.userName.length)
        assertTrue(!viewModel.settings.value.userName.contains('\n'))
        assertTrue(!viewModel.settings.value.userName.contains('\r'))

        assertEquals(MAX_CURRENCY_LENGTH, viewModel.settings.value.currency.length)
        assertTrue(!viewModel.settings.value.currency.contains('\n'))

        collectJob.cancel()
        loadedJob.cancel()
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

        assertEquals(AppThemeMode.DARK, viewModel.settings.value.themeMode)
        assertTrue(viewModel.settings.value.carryOverLeftover)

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

        assertEquals(23, viewModel.settings.value.reminderHour)
        assertEquals(0, viewModel.settings.value.reminderMinute)
        assertEquals("Asia/Manila|+08:00", viewModel.settings.value.lastReminderZoneSignature)
        assertEquals(23, callbackHour)
        assertEquals(0, callbackMinute)

        collectJob.cancel()
    }
}

private class FakeSettingsRepository : SettingsRepository {
    private val state = MutableStateFlow(UserSettings())
    override val settingsFlow: Flow<UserSettings> = state

    override suspend fun updateUserName(name: String) {
        state.value = state.value.copy(userName = name)
    }

    override suspend fun updateCurrency(currency: String) {
        state.value = state.value.copy(currency = currency)
    }

    override suspend fun updateThemeMode(themeMode: AppThemeMode) {
        state.value = state.value.copy(themeMode = themeMode)
    }

    override suspend fun updateReminderTime(hour: Int, minute: Int) {
        state.value = state.value.copy(
            reminderHour = hour.coerceIn(0, 23),
            reminderMinute = minute.coerceIn(0, 59)
        )
    }

    override suspend fun updateCarryOverLeftover(carryOver: Boolean) {
        state.value = state.value.copy(carryOverLeftover = carryOver)
    }

    override suspend fun markNotificationPermissionRequested() {
        state.value = state.value.copy(hasRequestedNotificationPermission = true)
    }

    override suspend fun updateLastReminderZoneSignature(signature: String) {
        state.value = state.value.copy(lastReminderZoneSignature = signature)
    }
}
