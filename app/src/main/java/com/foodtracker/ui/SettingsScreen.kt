package com.foodtracker.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import kotlinx.coroutines.launch

private enum class Confirm { NONE, REPLACE_WITH_SAMPLE, CLEAR }

@Composable
fun SettingsScreen(vm: HomeViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val palette = LocalPalette.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var confirm by remember { mutableStateOf(Confirm.NONE) }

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
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.headline)
                }
                Text("Settings", color = palette.headline, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }

            Panel {
                Text("COMING NEXT", style = sectionTitleStyle())
                Text(
                    "Colors, cell mode, grid size, history length, graph window and the day " +
                        "rollover hour arrive in the next version.",
                    color = palette.secondary,
                    fontSize = 16.sp,
                )
            }

            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Developer options",
                        color = palette.headline,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = settings.developerOptions, onCheckedChange = vm::setDeveloperOptions)
                }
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
        Confirm.NONE -> Unit
    }
}

@Composable
private fun Panel(content: @Composable () -> Unit) {
    val palette = LocalPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.panel,
        border = BorderStroke(1.dp, palette.border),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
    }
}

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
