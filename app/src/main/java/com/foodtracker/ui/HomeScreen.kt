package com.foodtracker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodtracker.core.COUNT_CAP
import com.foodtracker.core.Category
import com.foodtracker.core.Counts
import com.foodtracker.core.daySummary
import com.foodtracker.core.historyDays
import com.foodtracker.core.luminance
import com.foodtracker.core.shortDate
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(vm: HomeViewModel, onOpenSettings: () -> Unit) {
    val palette = LocalPalette.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val counts by vm.allCounts.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Every return from the background resets the selection to today.
    LifecycleEventEffect(Lifecycle.Event.ON_START) { vm.onAppForeground() }

    val selectedCounts = counts[selected] ?: Counts.ZERO
    val totalDays = remember(counts, today) { historyDays(today, counts.keys.minOrNull()) }

    fun change(category: Category, delta: Int) {
        scope.launch {
            val ch = vm.change(category, delta)
            if (ch.old == ch.new) return@launch // long-press at 0: nothing to do
            context.shortVibration()
            snackbar.currentSnackbarData?.dismiss()
            val sign = if (delta > 0) "+1" else "−1"
            val result = snackbar.showSnackbar(
                message = "${category.label} $sign · ${shortDate(ch.date)}",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short, // about 4 seconds
            )
            if (result == SnackbarResult.ActionPerformed) vm.undo(ch)
        }
    }

    Scaffold(containerColor = palette.background) { insets ->
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(insets),
        ) {
            val screenHeight = maxHeight
            Column(
                Modifier
                    .fillMaxSize()
                    // 16 dp here + 12 dp panel padding keeps the graph ≥ 24 dp from the
                    // screen edge, clear of Samsung's edge swipe-back gesture.
                    .padding(horizontal = 16.dp),
            ) {
                TopBar(onOpenSettings)

                // Display panel: about a third of the screen height.
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(screenHeight / 3),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.panel,
                    border = BorderStroke(1.dp, palette.border),
                ) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HeatGrid(
                            today = today,
                            counts = counts,
                            weeks = settings.weeksHistory,
                            cellSizeDp = settings.gridCellSizeDp,
                            mode = settings.cellMode,
                            colors = settings.colors,
                            selected = selected,
                            onSelect = vm::select,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                        )
                        TrendGraph(
                            today = today,
                            counts = counts,
                            totalDays = totalDays,
                            defaultWindowDays = settings.graphWindowDays,
                            colors = settings.colors,
                            selected = selected,
                            onSelect = vm::select,
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxSize(),
                        )
                    }
                }

                // Middle: legend and the selected day's summary. The Undo bar appears at
                // the bottom of this area, so it never covers the buttons during quick taps.
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    Column(
                        Modifier.padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Legend(settings.colors.snacks, settings.colors.eatingOut)
                        Text(
                            daySummary(selected, selectedCounts),
                            color = palette.headline,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Tap a button to add 1 · hold to remove 1",
                            color = palette.secondary,
                            fontSize = 14.sp,
                        )
                    }
                    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
                }

                // Input area, in thumb reach.
                DateChips(today = today, selected = selected, onSelect = vm::select)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CategoryButton(
                        label = Category.SNACKS.label,
                        count = selectedCounts.snacks,
                        color = Color(settings.colors.snacks),
                        onTap = { change(Category.SNACKS, +1) },
                        onLongPress = { change(Category.SNACKS, -1) },
                        modifier = Modifier.weight(1f),
                    )
                    CategoryButton(
                        label = Category.EATING_OUT.label,
                        count = selectedCounts.eatingOut,
                        color = Color(settings.colors.eatingOut),
                        onTap = { change(Category.EATING_OUT, +1) },
                        onLongPress = { change(Category.EATING_OUT, -1) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TopBar(onOpenSettings: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Food Tracker",
            color = palette.headline,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = palette.secondary)
        }
    }
}

@Composable
private fun Legend(snacks: Int, eatingOut: Int) {
    val palette = LocalPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(Category.SNACKS.label to snacks, Category.EATING_OUT.label to eatingOut).forEach { (name, c) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(c)),
                )
                Spacer(Modifier.width(8.dp))
                Text(name, color = palette.secondary, fontSize = 16.sp)
            }
        }
        Text("darkest = $COUNT_CAP+", color = palette.secondary, fontSize = 14.sp)
    }
}

private val chipDay = DateTimeFormatter.ofPattern("EEE", Locale.US)

/** Today and the six previous days. Older days are picked on the grid or graph. */
@Composable
private fun DateChips(today: LocalDate, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    val palette = LocalPalette.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0..6) {
            val date = today.minusDays(i.toLong())
            val isSelected = date == selected
            val shape = RoundedCornerShape(10.dp)
            Column(
                Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (isSelected) palette.title else palette.panel)
                    .border(1.dp, if (isSelected) palette.title else palette.border, shape)
                    .clickable { onSelect(date) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val fg = if (isSelected) palette.background else palette.headline
                Text(
                    if (i == 0) "Today" else chipDay.format(date),
                    color = if (isSelected) fg else palette.secondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
                Text(
                    date.dayOfMonth.toString(),
                    color = fg,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoryButton(
    label: String,
    count: Int,
    color: Color,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textColor = if (luminance(color.toArgb()) > 0.35) Color(0xFF111418) else Color.White
    Column(
        modifier
            .height(110.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(color)
            .combinedClickable(onClick = onTap, onLongClick = onLongPress),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(label, color = textColor, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(count.toString(), color = textColor, fontSize = 34.sp, fontWeight = FontWeight.Bold)
    }
}
