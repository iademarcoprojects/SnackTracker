package com.foodtracker.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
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
import com.foodtracker.core.ShadeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "settings")

data class AppSettings(
    val rolloverHour: Int = DEFAULT_ROLLOVER_HOUR,
    val cellMode: CellMode = CellMode.SPLIT,
    val gridCellSizeDp: Int = 16,
    val weeksHistory: Int = 45,
    val graphWindowDays: Int = 14,
    /** Colors used in light mode, and in dark mode too when [separateDarkColors] is off. */
    val lightColors: ColorParams = ColorParams.LIGHT_DEFAULT,
    /** Colors used only in dark mode, when [separateDarkColors] is on. */
    val darkColors: ColorParams = ColorParams.DARK_DEFAULT,
    val separateDarkColors: Boolean = true,
    val developerOptions: Boolean = false,
) {
    /** The palette for the current theme. */
    fun colorsFor(dark: Boolean): ColorParams = if (dark && separateDarkColors) darkColors else lightColors
}

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.settingsStore

    private object Keys {
        val rollover = intPreferencesKey("rollover_hour")
        val cellMode = stringPreferencesKey("cell_mode")
        val cellSize = intPreferencesKey("grid_cell_size_dp")
        val weeks = intPreferencesKey("weeks_history")
        val graphDays = intPreferencesKey("graph_window_days")
        val separateDark = booleanPreferencesKey("separate_dark_colors")
        val developer = booleanPreferencesKey("developer_options")
    }

    /** The color keys of one palette; "light_" or "dark_" prefixed. */
    private class PaletteKeys(prefix: String) {
        val snacks = intPreferencesKey("${prefix}color_snacks")
        val eatingOut = intPreferencesKey("${prefix}color_eating_out")
        val snacksLow = intPreferencesKey("${prefix}color_snacks_low")
        val eatingOutLow = intPreferencesKey("${prefix}color_eating_out_low")
        val style = stringPreferencesKey("${prefix}shade_style")
        val tMin = doublePreferencesKey("${prefix}lightest_shade")
        val bias = doublePreferencesKey("${prefix}mix_bias")
        val vividness = doublePreferencesKey("${prefix}mix_vividness")
        val tMax = intPreferencesKey("${prefix}darkest_at_total")
    }

    private val lightKeys = PaletteKeys("light_")
    private val darkKeys = PaletteKeys("dark_")

    val settings: Flow<AppSettings> = store.data.map { it.toSettings() }

    suspend fun save(s: AppSettings) {
        store.edit { e ->
            e[Keys.rollover] = s.rolloverHour
            e[Keys.cellMode] = s.cellMode.name
            e[Keys.cellSize] = s.gridCellSizeDp
            e[Keys.weeks] = s.weeksHistory
            e[Keys.graphDays] = s.graphWindowDays
            e[Keys.separateDark] = s.separateDarkColors
            e[Keys.developer] = s.developerOptions
            e.put(lightKeys, s.lightColors)
            e.put(darkKeys, s.darkColors)
        }
    }

    private fun MutablePreferences.put(k: PaletteKeys, c: ColorParams) {
        this[k.snacks] = c.snacks
        this[k.eatingOut] = c.eatingOut
        this[k.snacksLow] = c.snacksLow
        this[k.eatingOutLow] = c.eatingOutLow
        this[k.style] = c.style.name
        this[k.tMin] = c.tMin
        this[k.bias] = c.bias
        this[k.vividness] = c.vividness
        this[k.tMax] = c.tMax
    }

    private fun Preferences.palette(k: PaletteKeys, d: ColorParams) = ColorParams(
        snacks = this[k.snacks] ?: d.snacks,
        eatingOut = this[k.eatingOut] ?: d.eatingOut,
        snacksLow = this[k.snacksLow] ?: d.snacksLow,
        eatingOutLow = this[k.eatingOutLow] ?: d.eatingOutLow,
        style = this[k.style]?.let { runCatching { ShadeStyle.valueOf(it) }.getOrNull() } ?: d.style,
        tMin = (this[k.tMin] ?: d.tMin).coerceIn(0.05, 1.0),
        bias = (this[k.bias] ?: d.bias).coerceIn(0.0, 1.0),
        vividness = (this[k.vividness] ?: d.vividness).coerceIn(0.0, 1.0),
        tMax = (this[k.tMax] ?: d.tMax).coerceIn(2, 8),
    )

    private fun Preferences.toSettings(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            rolloverHour = (this[Keys.rollover] ?: d.rolloverHour).coerceIn(0, 6),
            cellMode = this[Keys.cellMode]?.let { runCatching { CellMode.valueOf(it) }.getOrNull() } ?: d.cellMode,
            gridCellSizeDp = (this[Keys.cellSize] ?: d.gridCellSizeDp).coerceIn(10, 28),
            weeksHistory = (this[Keys.weeks] ?: d.weeksHistory).coerceIn(8, 104),
            graphWindowDays = (this[Keys.graphDays] ?: d.graphWindowDays).coerceIn(7, 90),
            lightColors = palette(lightKeys, d.lightColors),
            darkColors = palette(darkKeys, d.darkColors),
            separateDarkColors = this[Keys.separateDark] ?: d.separateDarkColors,
            developerOptions = this[Keys.developer] ?: d.developerOptions,
        )
    }
}
