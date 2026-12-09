package com.foodtracker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foodtracker.core.Category
import com.foodtracker.core.ColorParams
import com.foodtracker.core.Counts
import com.foodtracker.core.GraphWindow
import com.foodtracker.core.axisLabels
import com.foodtracker.core.dayAtX
import com.foodtracker.core.dayX
import com.foodtracker.core.yAxisMax
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Line/area graph of daily counts. Time runs left to right with today at the right
 * edge. Pinch to zoom horizontally, drag right to scroll back in time, tap to select a day.
 */
@Composable
fun TrendGraph(
    today: LocalDate,
    counts: Map<LocalDate, Counts>,
    totalDays: Int,
    defaultWindowDays: Int,
    colors: ColorParams,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val measurer = rememberTextMeasurer()
    var window by remember(defaultWindowDays) {
        mutableStateOf(GraphWindow(defaultWindowDays.toFloat(), 0f))
    }
    // Keep the window valid as history grows or shrinks.
    val win = window.clamped(totalDays)
    val labelStyle = TextStyle(color = palette.secondary, fontSize = 11.sp)

    Canvas(
        modifier
            .pointerInput(totalDays) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val plotLeft = PLOT_LEFT.toPx()
                    val plotWidth = size.width - plotLeft
                    // Measured in from the right edge, where today sits.
                    val focus = ((size.width - centroid.x) / plotWidth).coerceIn(0f, 1f)
                    window = window.clamped(totalDays)
                        .zoomed(zoom, focus, totalDays)
                        .panned(pan.x, plotWidth, totalDays)
                }
            }
            .pointerInput(totalDays, today) {
                detectTapGestures { pos ->
                    val plotLeft = PLOT_LEFT.toPx()
                    val plotWidth = size.width - plotLeft
                    val d = dayAtX(pos.x - plotLeft, window.clamped(totalDays), plotWidth)
                        .coerceAtMost(totalDays - 1)
                    onSelect(today.minusDays(d.toLong()))
                }
            },
    ) {
        val plotLeft = PLOT_LEFT.toPx()
        val plotTop = 8.dp.toPx()
        val plotBottom = size.height - LABEL_AREA.toPx()
        val plotWidth = size.width - plotLeft
        val plotHeight = plotBottom - plotTop
        if (plotWidth <= 0f || plotHeight <= 0f) return@Canvas

        val first = max(0, floor(win.offset).toInt() - 1)
        val last = min(totalDays - 1, ceil(win.offset + win.daysVisible).toInt() + 1)
        fun countsAt(d: Int) = counts[today.minusDays(d.toLong())] ?: Counts.ZERO
        val visibleMax = (first..last).maxOfOrNull { max(countsAt(it).snacks, countsAt(it).eatingOut) } ?: 0
        val yMax = yAxisMax(visibleMax)
        fun y(v: Int) = plotBottom - plotHeight * v / yMax.toFloat()
        fun x(d: Int) = plotLeft + dayX(d, win, plotWidth)

        // Gridlines and y labels.
        val step = max(1, ceil(yMax / 4f).toInt())
        for (v in 0..yMax step step) {
            val yy = y(v)
            drawLine(
                palette.gridline.copy(alpha = if (v == 0) 0.8f else 0.3f),
                Offset(plotLeft, yy), Offset(size.width, yy),
                strokeWidth = 1.dp.toPx(),
            )
            drawLabel(measurer, v.toString(), labelStyle, Offset(0f, yy), alignRightAt = plotLeft - 4.dp.toPx())
        }

        clipRect(plotLeft, 0f, size.width, plotBottom + 1f) {
            // Selected day marker.
            val sel = ChronoUnit.DAYS.between(selected, today).toInt()
            if (sel in first..last) {
                val sx = x(sel)
                drawLine(
                    palette.headline.copy(alpha = 0.45f),
                    Offset(sx, plotTop), Offset(sx, plotBottom),
                    strokeWidth = 1.5.dp.toPx(),
                )
            }
            for (category in Category.entries) {
                val color = Color(if (category == Category.SNACKS) colors.snacks else colors.eatingOut)
                val line = Path()
                val fill = Path()
                for (d in first..last) {
                    val px = x(d)
                    val py = y(countsAt(d)[category])
                    if (d == first) {
                        line.moveTo(px, py)
                        fill.moveTo(px, plotBottom)
                    } else {
                        line.lineTo(px, py)
                    }
                    fill.lineTo(px, py)
                }
                fill.lineTo(x(last), plotBottom)
                fill.close()
                drawPath(fill, color.copy(alpha = 0.25f))
                drawPath(
                    line, color,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }

        // Rotated date labels under the axis.
        val pxPerDay = plotWidth / win.daysVisible
        val labels = axisLabels(today, first, last, pxPerDay, MIN_LABEL_SPACING.toPx())
        for (label in labels) {
            val lx = x(label.daysAgo)
            if (lx < plotLeft - 1f || lx > size.width + 1f) continue
            val pivot = Offset(lx, plotBottom + 4.dp.toPx())
            val layout = measurer.measure(label.text, labelStyle)
            rotate(90f, pivot) {
                drawText(layout, topLeft = Offset(pivot.x, pivot.y - layout.size.height / 2f))
            }
        }
    }
}

private fun DrawScope.drawLabel(
    measurer: TextMeasurer,
    text: String,
    style: TextStyle,
    center: Offset,
    alignRightAt: Float,
) {
    val layout = measurer.measure(text, style)
    drawText(
        layout,
        topLeft = Offset(alignRightAt - layout.size.width, center.y - layout.size.height / 2f),
    )
}

private val PLOT_LEFT = 16.dp
private val LABEL_AREA = 40.dp
private val MIN_LABEL_SPACING = 16.dp
