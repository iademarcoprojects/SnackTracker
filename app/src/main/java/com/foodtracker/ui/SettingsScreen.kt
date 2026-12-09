package com.foodtracker.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodtracker.core.CellMode
import com.foodtracker.core.ColorParams
import kotlinx.coroutines.launch

private enum class Confirm { NONE, REPLACE_WITH_SAMPLE, CLEAR, RESET_COLORS }

/** Settings: every change is saved immediately. The color tuner comes first. */
@Composable
fun SettingsScreen(vm: HomeViewModel, onBack: () -> Unit, onAddWidget: () -> Unit) {
    val leave = {
        vm.flushSettings()
        onBack()
    }
    BackHandler(onBack = leave)
    val palette = LocalPalette.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var confirm by remember { mutableStateOf(Confirm.NONE) }
    // Which palette the tuner edits. Starts on the theme the phone is in now.
    var editDark by remember { mutableStateOf(palette.isDark) }
    val editingDark = editDark && settings.separateDarkColors

    fun fillSample() = scope.launch {
        vm.fillSampleData()
        snackbar.showSnackbar("Filled with about 20 weeks of sample data")
    }

    Scaffold(
        containerColor = palette.background,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { insets ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(insets)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = leave) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.headline)
                }
                Text("Settings", color = palette.headline, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }

            // ---- Color tuner ----
            Panel("COLORS") {
                SwitchRow("Separate dark-mode colors", settings.separateDarkColors) { on ->
                    vm.updateSettings { it.copy(separateDarkColors = on) }
                }
                if (settings.separateDarkColors) {
                    Segmented(
                        options = listOf(false to "Light mode colors", true to "Dark mode colors"),
                        selected = editDark,
                        onSelect = { editDark = it },
                    )
                } else {
                    Text(
                        "These colors are used in both light and dark mode.",
                        color = palette.secondary,
                        fontSize = 14.sp,
                    )
                }
                ColorTuner(
                    params = if (editingDark) settings.darkColors else settings.lightColors,
                    mode = settings.cellMode,
                    theme = if (editingDark || (palette.isDark && !settings.separateDarkColors)) DarkPalette else LightPalette,
                    onChange = { c ->
                        vm.updateSettings { if (editingDark) it.copy(darkColors = c) else it.copy(lightColors = c) }
                    },
                )
                OutlinedButton(onClick = { confirm = Confirm.RESET_COLORS }, modifier = Modifier.fillMaxWidth()) {
                    Text("Reset colors to defaults")
                }
            }

            // ---- Preview: both modes, both themes, side by side ----
            Panel("PREVIEW") {
                PreviewLegend()
                val light = settings.colorsFor(dark = false)
                val dark = settings.colorsFor(dark = true)
                for (mode in CellMode.entries) {
                    val name = if (mode == CellMode.SPLIT) "Split" else "Blended"
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PreviewMatrix("$name · light", light, mode, LightPalette, Modifier.weight(1f))
                        PreviewMatrix("$name · dark", dark, mode, DarkPalette, Modifier.weight(1f))
                    }
                }
            }

            // ---- Grid and graph ----
            Panel("GRID AND GRAPH") {
                Text("Cell mode", color = palette.headline, fontSize = 16.sp)
                Segmented(
                    options = listOf(CellMode.SPLIT to "Split", CellMode.BLENDED to "Blended"),
                    selected = settings.cellMode,
                    onSelect = { m -> vm.updateSettings { it.copy(cellMode = m) } },
                )
                Text(
                    if (settings.cellMode == CellMode.SPLIT) {
                        "Left half Snacks, right half Eating out."
                    } else {
                        "One color per day, mixed from both categories."
                    },
                    color = palette.secondary,
                    fontSize = 14.sp,
                )
                IntSlider("Grid cell size", "${settings.gridCellSizeDp} dp", settings.gridCellSizeDp, 10..28) { v ->
                    vm.updateSettings { it.copy(gridCellSizeDp = v) }
                }
                IntSlider("Weeks of history in grid", "${settings.weeksHistory}", settings.weeksHistory, 8..104) { v ->
                    vm.updateSettings { it.copy(weeksHistory = v) }
                }
                IntSlider("Graph default window", "${settings.graphWindowDays} days", settings.graphWindowDays, 7..90) { v ->
                    vm.updateSettings { it.copy(graphWindowDays = v) }
                }
            }

            // ---- Day ----
            Panel("DAY") {
                IntSlider("Day rollover hour", rolloverText(settings.rolloverHour), settings.rolloverHour, 0..6) { v ->
                    vm.updateSettings { it.copy(rolloverHour = v) }
                }
                Text(
                    "A new day starts at this time, so a late-night snack counts toward the day before.",
                    color = palette.secondary,
                    fontSize = 14.sp,
                )
            }

            // ---- Widget ----
            Panel("WIDGET") {
                Text(
                    "A mini grid for your home screen. Tap it to open the app. You can also " +
                        "long-press the app icon and choose Add widget.",
                    color = palette.secondary,
                    fontSize = 14.sp,
                )
                OutlinedButton(onClick = onAddWidget, modifier = Modifier.fillMaxWidth()) {
                    Text("Add widget to home screen")
                }
            }

            // ---- Developer ----
            Panel {
                SwitchRow("Developer options", settings.developerOptions, vm::setDeveloperOptions)
                if (settings.developerOptions) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                if (vm.isDataEmpty()) fillSample() else confirm = Confirm.REPLACE_WITH_SAMPLE
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Fill with sample data") }
                    OutlinedButton(
                        onClick = { confirm = Confirm.CLEAR },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Clear all data") }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    when (confirm) {
        Confirm.REPLACE_WITH_SAMPLE -> ConfirmDialog(
            title = "Replace your data?",
            text = "You already have logged days. Sample data will replace ALL of them. This cannot be undone.",
            confirmLabel = "Replace",
            onConfirm = { confirm = Confirm.NONE; fillSample() },
            onDismiss = { confirm = Confirm.NONE },
        )
        Confirm.CLEAR -> ConfirmDialog(
            title = "Clear all data?",
            text = "This deletes every logged day. It cannot be undone.",
            confirmLabel = "Delete everything",
            onConfirm = {
                confirm = Confirm.NONE
                scope.launch {
                    vm.clearAllData()
                    snackbar.showSnackbar("All data cleared")
                }
            },
            onDismiss = { confirm = Confirm.NONE },
        )
        Confirm.RESET_COLORS -> ConfirmDialog(
            title = "Reset colors?",
            text = "Both the light and dark palettes go back to the default ramps. Your logged data is not affected.",
            confirmLabel = "Reset",
            onConfirm = {
                confirm = Confirm.NONE
                vm.updateSettings {
                    it.copy(
                        lightColors = ColorParams.LIGHT_DEFAULT,
                        darkColors = ColorParams.DARK_DEFAULT,
                        separateDarkColors = true,
                    )
                }
            },
            onDismiss = { confirm = Confirm.NONE },
        )
        Confirm.NONE -> Unit
    }
}

private fun rolloverText(hour: Int) = if (hour == 0) "Midnight" else "$hour:00 a.m."

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
