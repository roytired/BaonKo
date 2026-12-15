package com.baonko.app.ui.home

import com.baonko.app.data.BaonEntryDao
import com.baonko.app.data.BaonEntryEntity
import com.baonko.app.data.BaonRepository
import com.baonko.app.data.RoomBaonRepository
import com.baonko.app.data.formatEntryTime
import com.baonko.app.model.BaonEntry
import com.baonko.app.model.MAX_NOTE_LENGTH
import com.baonko.app.model.UserSettings
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

        val sodaEntry = viewModel.uiState.value.todayEntries.first { it.note == "Soda" }
        viewModel.deleteEntry(sodaEntry.id)
        advanceUntilIdle()

        assertEquals(500.0, viewModel.uiState.value.dailyBalance, 0.001)
        assertEquals(1, viewModel.uiState.value.todayEntries.size)

        viewModel.restoreEntry(sodaEntry)
        advanceUntilIdle()

        assertEquals(480.0, viewModel.uiState.value.dailyBalance, 0.001)
        assertEquals(2, viewModel.uiState.value.todayEntries.size)

        collectJob.cancel()
    }

    @Test
    fun refreshTodayDate_rollsOverToNewDayAndExcludesFutureEntries() = runTest {
        val repository = FakeBaonRepository()
        repository.addEntry(amount = 300.0, note = "Day 1", isAddition = true, dateKey = "2026-12-14")
        repository.addEntry(amount = 999.0, note = "Future", isAddition = true, dateKey = "2026-12-16")

        var currentDate = "2026-12-14"
        val settingsFlow = MutableStateFlow(UserSettings(carryOverLeftover = true))
        val viewModel = HomeViewModel(
            repository = repository,
            settingsFlow = settingsFlow,
            todayDateKeyProvider = { currentDate }
        )

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(300.0, viewModel.uiState.value.dailyBalance, 0.001)
        assertEquals(0.0, viewModel.uiState.value.carriedOverAmount, 0.001)

        // Advance past midnight
        currentDate = "2026-12-15"
        viewModel.refreshTodayDate()
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.todayEntries.size)
        assertEquals(300.0, viewModel.uiState.value.carriedOverAmount, 0.001)
        assertEquals(300.0, viewModel.uiState.value.dailyBalance, 0.001)

        collectJob.cancel()
    }

    @Test
    fun addEntry_rejectsInvalidAmounts() = runTest {
        val repository = FakeBaonRepository()
        val viewModel = HomeViewModel(
            repository = repository,
            todayDateKeyProvider = { "2026-12-14" }
        )

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.addEntry(amount = 0.0, note = "Zero", isAddition = true)
        viewModel.addEntry(amount = -10.0, note = "Negative", isAddition = true)
        viewModel.addEntry(amount = Double.POSITIVE_INFINITY, note = "Inf", isAddition = true)
        viewModel.addEntry(amount = Double.NaN, note = "NaN", isAddition = true)
        viewModel.addEntry(amount = 1_000_000_000.0, note = "Huge", isAddition = true)
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.todayEntries.size)
        assertEquals(0.0, viewModel.uiState.value.dailyBalance, 0.0)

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

    @Test
    fun uiState_isLoadedTransitionsFromFalseToTrueAfterEmission() = runTest {
        val repository = FakeBaonRepository()
        val viewModel = HomeViewModel(
            repository = repository,
            todayDateKeyProvider = { "2026-12-14" }
        )

        assertFalse(viewModel.uiState.value.isLoaded)

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isLoaded)
        collectJob.cancel()
    }

    @Test
    fun addEntry_sanitizesNotesAndAppliesBlankDefaults() = runTest {
        val repository = FakeBaonRepository()
        val viewModel = HomeViewModel(
            repository = repository,
            todayDateKeyProvider = { "2026-12-14" }
        )

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.addEntry(amount = 50.0, note = "  Lunch\nwith\rfriends  ", isAddition = false)
        viewModel.addEntry(amount = 100.0, note = "   ", isAddition = true)
        viewModel.addEntry(amount = 20.0, note = "\n\r", isAddition = false)
        viewModel.addEntry(amount = 10.0, note = "A".repeat(MAX_NOTE_LENGTH - 1) + "💰", isAddition = false)
        advanceUntilIdle()

        val notes = viewModel.uiState.value.todayEntries.map { it.note }
        assertTrue(notes.contains("Lunch with friends"))
        assertTrue(notes.contains("Baon Added"))
        assertTrue(notes.contains("Purchase"))
        assertTrue(notes.contains("A".repeat(MAX_NOTE_LENGTH - 1)))
        assertTrue(notes.none { it.contains('\n') || it.contains('\r') })

        collectJob.cancel()
    }

    @Test
    fun refreshTodayDate_reformatsTimeLabelsWhenTimezoneChangesOnSameDate() = runTest {
        val fixedTimestamp = Instant.parse("2026-12-14T02:00:00Z").toEpochMilli()
        val repository = FakeBaonRepository()
        repository.addEntry(
            amount = 200.0,
            note = "Morning Baon",
            isAddition = true,
            timestampMillis = fixedTimestamp,
            dateKey = "2026-12-14"
        )

        var activeZone = ZoneId.of("UTC")
        val viewModel = HomeViewModel(
            repository = repository,
            todayDateKeyProvider = { "2026-12-14" },
            zoneIdProvider = { activeZone }
        )

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(
            formatEntryTime(fixedTimestamp, ZoneId.of("UTC")),
            viewModel.uiState.value.todayEntries.single().timeLabel
        )

        // Change timezone while staying on the same calendar date
        activeZone = ZoneId.of("Asia/Manila")
        viewModel.refreshTodayDate()
        advanceUntilIdle()

        assertEquals(
            formatEntryTime(fixedTimestamp, ZoneId.of("Asia/Manila")),
            viewModel.uiState.value.todayEntries.single().timeLabel
        )

        collectJob.cancel()
    }

    @Test
    fun roomBaonRepository_restoreEntryPreservesExactIdTimestampAndDateKey() = runTest {
        val dao = FakeBaonEntryDao()
        val repository = RoomBaonRepository(dao)
        val original = BaonEntry(
            id = 42L,
            amount = 75.50,
            note = "Jeepney",
            isAddition = false,
            timeLabel = "8:15 AM",
            dateKey = "2026-12-13",
            timestampMillis = 1765613700000L
        )

        repository.restoreEntry(original)
        val stored = repository.observeEntriesUpToDate("2026-12-14").first().single()

        assertEquals(42L, stored.id)
        assertEquals(75.50, stored.amount, 0.0)
        assertEquals("Jeepney", stored.note)
        assertFalse(stored.isAddition)
        assertEquals("2026-12-13", stored.dateKey)
        assertEquals(1765613700000L, stored.timestampMillis)
    }

    @Test
    fun carryOverLeftover_propagatesNegativePriorBalance() = runTest {
        val repository = FakeBaonRepository()
        repository.addEntry(amount = 50.0, note = "Yesterday overspend", isAddition = false, dateKey = "2026-12-13")
        repository.addEntry(amount = 200.0, note = "Today baon", isAddition = true, dateKey = "2026-12-14")

        val viewModel = HomeViewModel(
            repository = repository,
            settingsFlow = MutableStateFlow(UserSettings(carryOverLeftover = true)),
            todayDateKeyProvider = { "2026-12-14" }
        )

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(-50.0, viewModel.uiState.value.carriedOverAmount, 0.001)
        assertEquals(150.0, viewModel.uiState.value.dailyBalance, 0.001)

        collectJob.cancel()
    }

    @Test
    fun addEntry_afterMidnightWithoutManualRefresh_rollsDateForward() = runTest {
        val repository = FakeBaonRepository()
        repository.addEntry(amount = 100.0, note = "Yesterday", isAddition = true, dateKey = "2026-12-14")

        var currentDate = "2026-12-14"
        val viewModel = HomeViewModel(
            repository = repository,
            settingsFlow = MutableStateFlow(UserSettings(carryOverLeftover = false)),
            todayDateKeyProvider = { currentDate }
        )

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.todayEntries.size)

        // Clock crosses midnight without calling refreshTodayDate() first
        currentDate = "2026-12-15"
        viewModel.addEntry(amount = 250.0, note = "New Day", isAddition = true)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.todayEntries.size)
        assertEquals("New Day", viewModel.uiState.value.todayEntries.single().note)
        assertEquals(250.0, viewModel.uiState.value.dailyBalance, 0.001)

        collectJob.cancel()
    }

    @Test
    fun restoreEntry_rejectsInvalidAmounts() = runTest {
        val repository = FakeBaonRepository()
        val viewModel = HomeViewModel(
            repository = repository,
            todayDateKeyProvider = { "2026-12-14" }
        )

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        listOf(0.0, -5.0, Double.NaN, Double.POSITIVE_INFINITY).forEachIndexed { idx, invalidAmount ->
            viewModel.restoreEntry(
                BaonEntry(
                    id = idx + 1L,
                    amount = invalidAmount,
                    note = "Invalid",
                    isAddition = true,
                    timeLabel = "8:00 AM",
                    dateKey = "2026-12-14"
                )
            )
        }
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.todayEntries.size)
        assertEquals(0.0, viewModel.uiState.value.dailyBalance, 0.0)

        collectJob.cancel()
    }

    @Test
    fun writeFailures_areHandledGracefullyWithoutCrashing() = runTest {
        val repository = FakeBaonRepository().apply {
            writeException = IllegalStateException("Disk I/O failure")
        }
        val viewModel = HomeViewModel(
            repository = repository,
            todayDateKeyProvider = { "2026-12-14" }
        )

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.addEntry(amount = 100.0, note = "Lunch", isAddition = true)
        viewModel.deleteEntry(1L)
        viewModel.restoreEntry(
            BaonEntry(
                id = 1L,
                amount = 100.0,
                note = "Lunch",
                isAddition = true,
                timeLabel = "12:00 PM",
                dateKey = "2026-12-14"
            )
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isLoaded)
        assertEquals(0, viewModel.uiState.value.todayEntries.size)

        collectJob.cancel()
    }
}

private class FakeBaonEntryDao : BaonEntryDao {
    private val rows = MutableStateFlow<List<BaonEntryEntity>>(emptyList())

    override fun observeEntriesForDate(dateKey: String): Flow<List<BaonEntryEntity>> {
        return rows.map { list -> list.filter { it.dateKey == dateKey } }
    }

    override fun observeEntriesUpToDate(dateKey: String): Flow<List<BaonEntryEntity>> {
        return rows.map { list -> list.filter { it.dateKey <= dateKey } }
    }

    override fun observeAllEntries(): Flow<List<BaonEntryEntity>> = rows

    override suspend fun insert(entry: BaonEntryEntity) {
        val filtered = rows.value.filterNot { it.id == entry.id && entry.id != 0L }
        rows.value = listOf(entry) + filtered
    }

    override suspend fun deleteById(entryId: Long) {
        rows.value = rows.value.filterNot { it.id == entryId }
    }
}

private class FakeBaonRepository : BaonRepository {
    private data class StoredEntry(val entry: BaonEntry, val dateKey: String)

    var writeException: Throwable? = null
    private var nextId = 1L
    private val items = MutableStateFlow<List<StoredEntry>>(emptyList())

    override fun observeEntriesForDate(dateKey: String): Flow<List<BaonEntry>> {
        return items.map { list -> list.filter { it.dateKey == dateKey }.map { it.entry } }
    }

    override fun observeEntriesUpToDate(dateKey: String): Flow<List<BaonEntry>> {
        return items.map { list -> list.filter { it.dateKey <= dateKey }.map { it.entry } }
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
        writeException?.let { throw it }
        val newEntry = BaonEntry(
            id = nextId++,
            amount = amount,
            note = note,
            isAddition = isAddition,
            timeLabel = "10:00 AM",
            dateKey = dateKey,
            timestampMillis = timestampMillis
        )
        items.value = listOf(StoredEntry(newEntry, dateKey)) + items.value
    }

    override suspend fun restoreEntry(entry: BaonEntry) {
        writeException?.let { throw it }
        val restoredDateKey = entry.dateKey.ifBlank { "2026-12-14" }
        items.value = listOf(StoredEntry(entry.copy(dateKey = restoredDateKey), restoredDateKey)) + items.value
    }

    override suspend fun deleteEntry(entryId: Long) {
        writeException?.let { throw it }
        items.value = items.value.filterNot { it.entry.id == entryId }
    }
}
