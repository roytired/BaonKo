package com.baonko.app.ui.home

import com.baonko.app.data.BaonRepository
import com.baonko.app.model.BaonEntry
import com.baonko.app.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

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
    fun addAndDeleteEntries_updatesBalanceAndTodayHistory() = runTest {
        val repository = FakeBaonRepository()
        val viewModel = HomeViewModel(
            repository = repository,
            todayDateKeyProvider = { "2026-12-14" }
        )

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.addEntry(amount = 500.0, note = "Daily Allowance", isAddition = true)
        viewModel.addEntry(amount = 20.0, note = "Soda", isAddition = false)
        advanceUntilIdle()

        assertEquals(480.0, viewModel.uiState.value.dailyBalance, 0.001)
        assertEquals(2, viewModel.uiState.value.todayEntries.size)

        val sodaId = viewModel.uiState.value.todayEntries.first { it.note == "Soda" }.id
        viewModel.deleteEntry(sodaId)
        advanceUntilIdle()

        assertEquals(500.0, viewModel.uiState.value.dailyBalance, 0.001)
        assertEquals(1, viewModel.uiState.value.todayEntries.size)

        collectJob.cancel()
    }

    @Test
    fun resetDailyVsCarryOver_computesExpectedBalance() = runTest {
        val repository = FakeBaonRepository()
        // Yesterday had 150 Pesos leftover
        repository.addEntry(
            amount = 200.0,
            note = "Yesterday Baon",
            isAddition = true,
            dateKey = "2026-12-13"
        )
        repository.addEntry(
            amount = 50.0,
            note = "Snacks",
            isAddition = false,
            dateKey = "2026-12-13"
        )
        // Today has 400 Pesos net
        repository.addEntry(
            amount = 400.0,
            note = "Today Baon",
            isAddition = true,
            dateKey = "2026-12-14"
        )

        val settingsFlow = MutableStateFlow(
            UserSettings(
                userName = "Maria",
                currency = "Pesos",
                carryOverLeftover = false
            )
        )
        val viewModel = HomeViewModel(
            repository = repository,
            settingsFlow = settingsFlow,
            todayDateKeyProvider = { "2026-12-14" }
        )

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        // Reset daily mode: ignores yesterday's +150
        assertEquals("Maria", viewModel.uiState.value.userName)
        assertEquals("₱", viewModel.uiState.value.currencySymbol)
        assertEquals(400.0, viewModel.uiState.value.dailyBalance, 0.001)
        assertEquals(0.0, viewModel.uiState.value.carriedOverAmount, 0.001)
        assertEquals(1, viewModel.uiState.value.todayEntries.size)

        // Switch to Carry over mode + USD currency live
        settingsFlow.value = settingsFlow.value.copy(
            currency = "USD",
            carryOverLeftover = true
        )
        advanceUntilIdle()

        assertEquals("USD", viewModel.uiState.value.currencyLabel)
        assertEquals("$", viewModel.uiState.value.currencySymbol)
        assertEquals(550.0, viewModel.uiState.value.dailyBalance, 0.001)
        assertEquals(150.0, viewModel.uiState.value.carriedOverAmount, 0.001)
        assertEquals(1, viewModel.uiState.value.todayEntries.size)

        collectJob.cancel()
    }
}

private class FakeBaonRepository : BaonRepository {
    private data class StoredEntry(val entry: BaonEntry, val dateKey: String)

    private var nextId = 1L
    private val items = MutableStateFlow<List<StoredEntry>>(emptyList())

    override fun observeEntriesForDate(dateKey: String): Flow<List<BaonEntry>> {
        return items.map { list -> list.filter { it.dateKey == dateKey }.map { it.entry } }
    }

    override fun observeAllEntries(): Flow<List<BaonEntry>> {
        return items.map { list -> list.map { it.entry } }
    }

    override suspend fun addEntry(
        amount: Double,
        note: String,
        isAddition: Boolean,
        timestampMillis: Long,
        dateKey: String
    ) {
        val newEntry = BaonEntry(
            id = nextId++,
            amount = amount,
            note = note,
            isAddition = isAddition,
            timeLabel = "10:00 AM"
        )
        items.value = listOf(StoredEntry(newEntry, dateKey)) + items.value
    }

    override suspend fun deleteEntry(entryId: Long) {
        items.value = items.value.filterNot { it.entry.id == entryId }
    }
}
