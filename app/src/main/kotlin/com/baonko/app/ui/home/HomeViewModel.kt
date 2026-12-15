package com.baonko.app.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.baonko.app.data.BaonDatabase
import com.baonko.app.data.BaonRepository
import com.baonko.app.data.DataStoreSettingsRepository
import com.baonko.app.data.RoomBaonRepository
import com.baonko.app.data.formatEntryTime
import com.baonko.app.data.todayDateKey
import com.baonko.app.model.BaonEntry
import com.baonko.app.model.MAX_NOTE_LENGTH
import com.baonko.app.model.UserSettings
import com.baonko.app.model.calculateBalance
import com.baonko.app.model.isValidEntryAmount
import com.baonko.app.model.normalizeAmount
import com.baonko.app.model.takeSafeChars
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Snapshot of everything HomeScreen needs to render.
 */
data class HomeUiState(
    val userName: String = "Juan",
    val currencyLabel: String = "Pesos",
    val currencySymbol: String = "₱",
    val todayEntries: List<BaonEntry> = emptyList(),
    val dailyBalance: Double = 0.0,
    val carriedOverAmount: Double = 0.0,
    val carryOverLeftover: Boolean = false,
    val isLoaded: Boolean = false
)

/**
 * Connects HomeScreen to Room (baon entries) and DataStore (user settings).
 * Supports both "Reset daily" and "Carry over" leftover-baon behavior live.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repository: BaonRepository,
    settingsFlow: Flow<UserSettings> = flowOf(UserSettings()),
    private val todayDateKeyProvider: () -> String = ::todayDateKey,
    private val zoneIdProvider: () -> ZoneId = ZoneId::systemDefault
) : ViewModel() {

    private val currentDateAndZone = MutableStateFlow(todayDateKeyProvider() to zoneIdProvider())

    private val entriesUpToTodayFlow = currentDateAndZone.flatMapLatest { (dateKey, zoneId) ->
        repository.observeEntriesUpToDate(dateKey).map { entries -> Triple(dateKey, zoneId, entries) }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        entriesUpToTodayFlow,
        settingsFlow
    ) { (dateKey, zoneId, entriesUpToToday), settings ->
        val todayEntries = entriesUpToToday
            .filter { it.dateKey == dateKey }
            .map { entry ->
                if (entry.timestampMillis > 0L) {
                    entry.copy(timeLabel = formatEntryTime(entry.timestampMillis, zoneId))
                } else {
                    entry
                }
            }
        val priorEntries = entriesUpToToday.filter { it.dateKey < dateKey }
        val todayNet = calculateBalance(todayEntries)
        val priorNet = calculateBalance(priorEntries)
        val totalNet = calculateBalance(entriesUpToToday)
        val carryOver = settings.carryOverLeftover

        HomeUiState(
            userName = settings.displayName,
            currencyLabel = settings.displayCurrency,
            currencySymbol = settings.currencySymbol,
            todayEntries = todayEntries,
            dailyBalance = if (carryOver) totalNet else todayNet,
            carriedOverAmount = if (carryOver) priorNet else 0.0,
            carryOverLeftover = carryOver,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun refreshTodayDate() {
        currentDateAndZone.value = todayDateKeyProvider() to zoneIdProvider()
    }

    fun addEntry(amount: Double, note: String, isAddition: Boolean) {
        if (!isValidEntryAmount(amount)) return
        val normalizedAmount = normalizeAmount(amount)
        val defaultNote = if (isAddition) "Baon Added" else "Purchase"
        val sanitizedNote = takeSafeChars(
            note
                .replace('\r', ' ')
                .replace('\n', ' ')
                .trim(),
            MAX_NOTE_LENGTH
        ).ifEmpty { defaultNote }

        val dateKey = todayDateKeyProvider()
        currentDateAndZone.value = dateKey to zoneIdProvider()
        viewModelScope.launch {
            try {
                repository.addEntry(
                    amount = normalizedAmount,
                    note = sanitizedNote,
                    isAddition = isAddition,
                    dateKey = dateKey
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep UI stable if storage write fails
            }
        }
    }

    fun deleteEntry(entryId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteEntry(entryId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep UI stable if storage delete fails
            }
        }
    }

    fun restoreEntry(entry: BaonEntry) {
        if (!isValidEntryAmount(entry.amount)) return
        viewModelScope.launch {
            try {
                repository.restoreEntry(entry.copy(amount = normalizeAmount(entry.amount)))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep UI stable if storage restore fails
            }
        }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory {
            val database = BaonDatabase.getInstance(context)
            val repository = RoomBaonRepository(database.baonEntryDao())
            val settingsRepository = DataStoreSettingsRepository.getInstance(context)
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(
                        repository = repository,
                        settingsFlow = settingsRepository.settingsFlow
                    ) as T
                }
            }
        }
    }
}
