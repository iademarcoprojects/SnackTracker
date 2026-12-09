package com.foodtracker.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.foodtracker.core.CellMode
import com.foodtracker.core.ColorParams
import com.foodtracker.core.DEFAULT_ROLLOVER_HOUR
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "settings")

data class AppSettings(
    val rolloverHour: Int = DEFAULT_ROLLOVER_HOUR,
    val cellMode: CellMode = CellMode.SPLIT,
    val gridCellSizeDp: Int = 16,
    val weeksHistory: Int = 45,
    val graphWindowDays: Int = 14,
    val colors: ColorParams = ColorParams(),
    val developerOptions: Boolean = false,
)

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.settingsStore

    private object Keys {
        val rollover = intPreferencesKey("rollover_hour")
        val cellMode = stringPreferencesKey("cell_mode")
        val cellSize = intPreferencesKey("grid_cell_size_dp")
        val weeks = intPreferencesKey("weeks_history")
        val graphDays = intPreferencesKey("graph_window_days")
        val snacksColor = intPreferencesKey("color_snacks")
        val eatingOutColor = intPreferencesKey("color_eating_out")
        val tMin = doublePreferencesKey("lightest_shade")
        val bias = doublePreferencesKey("mix_bias")
        val vividness = doublePreferencesKey("mix_vividness")
        val tMax = intPreferencesKey("darkest_at_total")
        val developer = booleanPreferencesKey("developer_options")
    }

    val settings: Flow<AppSettings> = store.data.map { it.toSettings() }

    private fun Preferences.toSettings(): AppSettings {
        val d = AppSettings()
        val dc = d.colors
        return AppSettings(
            rolloverHour = (this[Keys.rollover] ?: d.rolloverHour).coerceIn(0, 6),
            cellMode = this[Keys.cellMode]?.let { runCatching { CellMode.valueOf(it) }.getOrNull() } ?: d.cellMode,
            gridCellSizeDp = (this[Keys.cellSize] ?: d.gridCellSizeDp).coerceIn(10, 28),
            weeksHistory = (this[Keys.weeks] ?: d.weeksHistory).coerceIn(8, 104),
            graphWindowDays = (this[Keys.graphDays] ?: d.graphWindowDays).coerceIn(7, 90),
            colors = ColorParams(
                snacks = this[Keys.snacksColor] ?: dc.snacks,
                eatingOut = this[Keys.eatingOutColor] ?: dc.eatingOut,
                tMin = this[Keys.tMin] ?: dc.tMin,
                bias = this[Keys.bias] ?: dc.bias,
                vividness = this[Keys.vividness] ?: dc.vividness,
                tMax = this[Keys.tMax] ?: dc.tMax,
            ),
            developerOptions = this[Keys.developer] ?: d.developerOptions,
        )
    }

    suspend fun setDeveloperOptions(on: Boolean) {
        store.edit { it[Keys.developer] = on }
    }
}
