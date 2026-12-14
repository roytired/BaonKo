package com.baonko.app.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.baonko.app.data.BaonDatabase
import com.baonko.app.data.BaonRepository
import com.baonko.app.data.DataStoreSettingsRepository
import com.baonko.app.data.RoomBaonRepository
import com.baonko.app.data.todayDateKey
import com.baonko.app.model.BaonEntry
import com.baonko.app.model.UserSettings
import com.baonko.app.model.calculateBalance
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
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
    val carryOverLeftover: Boolean = false
)

/**
 * Connects HomeScreen to Room (baon entries) and DataStore (user settings).
 * Supports both "Reset daily" and "Carry over" leftover-baon behavior live.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repository: BaonRepository,
    settingsFlow: Flow<UserSettings> = flowOf(UserSettings()),
    private val todayDateKeyProvider: () -> String = ::todayDateKey
) : ViewModel() {

    private val currentDateKey = MutableStateFlow(todayDateKeyProvider())

    private val todayEntriesFlow = currentDateKey.flatMapLatest { dateKey ->
        repository.observeEntriesForDate(dateKey)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        todayEntriesFlow,
        repository.observeAllEntries(),
        settingsFlow
    ) { todayEntries, allEntries, settings ->
        val todayNet = calculateBalance(todayEntries)
        val allNet = calculateBalance(allEntries)
        val priorNet = allNet - todayNet
        val carryOver = settings.carryOverLeftover

        HomeUiState(
            userName = settings.displayName,
            currencyLabel = settings.displayCurrency,
            currencySymbol = settings.currencySymbol,
            todayEntries = todayEntries,
            dailyBalance = if (carryOver) allNet else todayNet,
            carriedOverAmount = if (carryOver) priorNet else 0.0,
            carryOverLeftover = carryOver
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun refreshTodayDate() {
        currentDateKey.value = todayDateKeyProvider()
    }

    fun addEntry(amount: Double, note: String, isAddition: Boolean) {
        val dateKey = todayDateKeyProvider()
        currentDateKey.value = dateKey
        viewModelScope.launch {
            repository.addEntry(
                amount = amount,
                note = note,
                isAddition = isAddition,
                dateKey = dateKey
            )
        }
    }

    fun deleteEntry(entryId: Long) {
        viewModelScope.launch {
            repository.deleteEntry(entryId)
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
