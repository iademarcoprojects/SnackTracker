package com.foodtracker

import android.app.Application
import com.foodtracker.data.AppDatabase
import com.foodtracker.data.CountsRepository
import com.foodtracker.data.SettingsRepository
import com.foodtracker.widget.WidgetUpdates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Holds the app-wide database and settings, created once on first use. */
class FoodTrackerApp : Application() {
    val database by lazy { AppDatabase.create(this) }
    val counts by lazy { CountsRepository(database.dayCounts()) }
    val settings by lazy { SettingsRepository(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        // Redraw the widget after any count or settings change (taps, undo, sample
        // data, colors, rollover hour...), batched so a burst of taps is one update.
        appScope.launch {
            combine(counts.allCounts, settings.settings) { c, s -> c to s }
                .drop(1)
                .debounce(400)
                .collect { WidgetUpdates.refresh(this@FoodTrackerApp) }
        }
        // Keep the daily widget refresh at the rollover hour.
        appScope.launch {
            var first = true
            settings.settings.map { it.rolloverHour }.distinctUntilChanged().collect { hour ->
                WidgetUpdates.scheduleRollover(this@FoodTrackerApp, hour, replace = !first)
                first = false
            }
        }
    }
}
