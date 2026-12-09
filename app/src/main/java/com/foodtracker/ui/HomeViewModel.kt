package com.foodtracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import com.foodtracker.FoodTrackerApp
import com.foodtracker.core.Category
import com.foodtracker.core.Counts
import com.foodtracker.core.logicalDate
import com.foodtracker.core.sampleData
import com.foodtracker.data.AppSettings
import com.foodtracker.data.CountChange
import com.foodtracker.data.CountsRepository
import com.foodtracker.data.SettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class HomeViewModel(
    private val counts: CountsRepository,
    private val settingsRepo: SettingsRepository,
) : ViewModel() {

    /**
     * Edits show up instantly (so sliders and the color previews feel live) and are
     * written to storage a moment after the last change.
     */
    private val draft = MutableStateFlow<AppSettings?>(null)
    private var saveJob: Job? = null

    val settings: StateFlow<AppSettings> = combine(settingsRepo.settings, draft) { stored, d -> d ?: stored }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    fun updateSettings(change: (AppSettings) -> AppSettings) {
        val next = change(settings.value)
        draft.value = next
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(300)
            settingsRepo.save(next)
        }
    }

    val allCounts: StateFlow<Map<LocalDate, Counts>> =
        counts.allCounts.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val clock = MutableStateFlow(LocalDateTime.now())

    /** Today's logical date, which moves at the rollover hour, not at midnight. */
    val today: StateFlow<LocalDate> = combine(clock, settings) { now, s -> logicalDate(now, s.rolloverHour) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, logicalDate(LocalDateTime.now(), AppSettings().rolloverHour))

    /** null means "today". */
    private val pickedDate = MutableStateFlow<LocalDate?>(null)

    val selected: StateFlow<LocalDate> = combine(pickedDate, today) { picked, t ->
        if (picked == null || picked.isAfter(t)) t else picked
    }.stateIn(viewModelScope, SharingStarted.Eagerly, today.value)

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    init {
        viewModelScope.launch {
            counts.allCounts.first()
            _isLoaded.value = true
        }
        // Keep "today" current while the app stays open across the rollover hour.
        viewModelScope.launch {
            while (true) {
                delay(30_000)
                clock.value = LocalDateTime.now()
            }
        }
    }

    /** Called every time the app comes back from the background. */
    fun onAppForeground() {
        clock.value = LocalDateTime.now()
        pickedDate.value = null
    }

    fun select(date: LocalDate) {
        pickedDate.value = if (date == today.value) null else date
    }

    suspend fun change(category: Category, delta: Int): CountChange =
        counts.change(selected.value, category, delta)

    fun undo(change: CountChange) {
        viewModelScope.launch { counts.set(change.date, change.category, change.old) }
    }

    /** Write any pending settings change right away (e.g. when leaving Settings). */
    fun flushSettings() {
        val pending = draft.value ?: return
        saveJob?.cancel()
        saveJob = viewModelScope.launch { settingsRepo.save(pending) }
    }

    // ---- Developer tools ----

    suspend fun isDataEmpty(): Boolean = counts.isEmpty()

    suspend fun fillSampleData() = counts.replaceAll(sampleData(today.value))

    suspend fun clearAllData() = counts.clear()

    fun setDeveloperOptions(on: Boolean) = updateSettings { it.copy(developerOptions = on) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as FoodTrackerApp
                HomeViewModel(app.counts, app.settings)
            }
        }
    }
}
