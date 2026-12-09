package com.foodtracker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.foodtracker.FoodTrackerApp
import com.foodtracker.MainActivity
import com.foodtracker.core.CellPaint
import com.foodtracker.core.Counts
import com.foodtracker.core.WIDGET_HEADER_DP
import com.foodtracker.core.cellPaint
import com.foodtracker.core.logicalDate
import com.foodtracker.core.weekStart
import com.foodtracker.core.widgetLayout
import com.foodtracker.data.AppSettings
import com.foodtracker.ui.AppPalette
import com.foodtracker.ui.DarkPalette
import com.foodtracker.ui.LightPalette
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Home-screen widget: a read-only mini version of the app's grid. Tapping it
 * anywhere opens the app. Every color is given for both light and dark mode, so
 * the phone switches the widget's theme by itself.
 */
class GridWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as FoodTrackerApp
        val firstCounts = app.counts.allCounts.first()
        val firstSettings = app.settings.settings.first()
        provideContent {
            val counts by app.counts.allCounts.collectAsState(firstCounts)
            val settings by app.settings.settings.collectAsState(firstSettings)
            WidgetContent(counts, settings)
        }
    }
}

/** A color that follows the system theme. */
private fun dayNight(light: Color, dark: Color): ColorProvider = DayNightColorProvider(day = light, night = dark)

private fun dayNight(pick: (AppPalette) -> Color) = dayNight(pick(LightPalette), pick(DarkPalette))

/** One cell's paint in both themes; null for days after today. */
private class CellColors(val light: CellPaint, val dark: CellPaint) {
    val uniform get() = light.left == light.right && dark.left == dark.right
}

@Composable
private fun WidgetContent(counts: Map<LocalDate, Counts>, settings: AppSettings) {
    val size = LocalSize.current
    val layout = widgetLayout(size.width.value, size.height.value, settings.weeksHistory)
    val today = logicalDate(LocalDateTime.now(), settings.rolloverHour)
    val firstWeek = weekStart(today)
    val lightColors = settings.colorsFor(dark = false)
    val darkColors = settings.colorsFor(dark = true)
    val lightBg = LightPalette.emptyCell.toArgb()
    val darkBg = DarkPalette.emptyCell.toArgb()

    val cells: List<CellColors?> = List(layout.weeks * 7) { i ->
        val date = firstWeek.minusWeeks((i / 7).toLong()).plusDays((i % 7).toLong())
        if (date.isAfter(today)) {
            null
        } else {
            val c = counts[date] ?: Counts.ZERO
            CellColors(
                cellPaint(c, settings.cellMode, lightColors, lightBg),
                cellPaint(c, settings.cellMode, darkColors, darkBg),
            )
        }
    }

    val cell = layout.cell.dp
    val gap = layout.gap.dp

    // Rounded panel with a thin border: an outer box in the border color, 1 dp
    // larger than the panel inside it.
    Box(
        GlanceModifier
            .fillMaxSize()
            .cornerRadius(16.dp)
            .background(dayNight { it.border })
            .padding(1.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Box(
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(15.dp)
                .background(dayNight { it.panel })
                .padding(layout.padding.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column {
                if (layout.showHeader) {
                    WeekRow(gap) { col ->
                        Text(
                            text = "SMTWTFS"[col].toString(),
                            style = TextStyle(
                                color = dayNight { it.secondary },
                                fontSize = (layout.cell * 0.62f).coerceIn(7f, 10f).sp,
                                textAlign = TextAlign.Center,
                            ),
                            modifier = GlanceModifier.width(cell).height(WIDGET_HEADER_DP.dp),
                        )
                    }
                    Spacer(GlanceModifier.height(2.dp))
                }
                // Glance allows at most 10 children per Row/Column, so weeks are
                // grouped: up to 5 groups of up to 5 weeks.
                val groups = (0 until layout.weeks).chunked(5)
                Column {
                    groups.forEachIndexed { gi, group ->
                        if (gi > 0) Spacer(GlanceModifier.height(gap))
                        Column {
                            group.forEachIndexed { wi, week ->
                                if (wi > 0) Spacer(GlanceModifier.height(gap))
                                WeekRow(gap) { col -> Cell(cells[week * 7 + col], cell) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 7 items with gaps, split in two rows (4 + 3) to stay under Glance's 10-child limit. */
@Composable
private fun WeekRow(gap: Dp, item: @Composable (Int) -> Unit) {
    Row {
        Row {
            for (col in 0..3) {
                if (col > 0) Spacer(GlanceModifier.width(gap))
                item(col)
            }
        }
        Spacer(GlanceModifier.width(gap))
        Row {
            for (col in 4..6) {
                if (col > 4) Spacer(GlanceModifier.width(gap))
                item(col)
            }
        }
    }
}

@Composable
private fun Cell(colors: CellColors?, size: Dp) {
    val radius = (size.value * 0.18f).dp
    when {
        colors == null -> {
            // Days after today: a faint outline, distinct from zero days.
            Box(
                GlanceModifier
                    .size(size)
                    .cornerRadius(radius)
                    .background(dayNight { it.border })
                    .padding(1.dp),
            ) {
                Box(GlanceModifier.fillMaxSize().cornerRadius(radius).background(dayNight { it.panel })) {}
            }
        }
        colors.uniform -> Box(
            GlanceModifier
                .size(size)
                .cornerRadius(radius)
                .background(dayNight(Color(colors.light.left), Color(colors.dark.left))),
        ) {}
        else -> Row(GlanceModifier.size(size).cornerRadius(radius)) {
            val half = (size.value / 2f).dp
            Box(
                GlanceModifier.width(half).height(size)
                    .background(dayNight(Color(colors.light.left), Color(colors.dark.left))),
            ) {}
            Box(
                GlanceModifier.width(half).height(size)
                    .background(dayNight(Color(colors.light.right), Color(colors.dark.right))),
            ) {}
        }
    }
}
