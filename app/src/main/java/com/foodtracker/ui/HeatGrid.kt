package com.foodtracker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.foodtracker.core.CellMode
import com.foodtracker.core.CellPaint
import com.foodtracker.core.ColorParams
import com.foodtracker.core.Counts
import com.foodtracker.core.cellPaint
import com.foodtracker.core.weekStart
import java.time.LocalDate

/**
 * Heat-map grid: 7 columns (Sun–Sat), current week on top, older weeks below.
 * Scrolls vertically when the history is taller than the space.
 */
@Composable
fun HeatGrid(
    today: LocalDate,
    counts: Map<LocalDate, Counts>,
    weeks: Int,
    cellSizeDp: Int,
    mode: CellMode,
    colors: ColorParams,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    BoxWithConstraints(modifier) {
        // Use the chosen size, but shrink to fit the width.
        val gapRatio = 0.16f
        val fitCell: Dp = maxWidth / (7 + 6 * gapRatio)
        val cell = min(cellSizeDp.dp, fitCell)
        val gap = (cell * gapRatio).coerceIn(1.5.dp, 3.dp)
        val gridWidth = cell * 7 + gap * 6
        val firstWeek = weekStart(today)
        val background = palette.emptyCell.toArgb()

        val paints: List<CellPaint?> = remember(today, counts, weeks, mode, colors, background) {
            List(weeks * 7) { i ->
                val date = firstWeek.minusWeeks((i / 7).toLong()).plusDays((i % 7).toLong())
                if (date.isAfter(today)) null
                else cellPaint(counts[date] ?: Counts.ZERO, mode, colors, background)
            }
        }

        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.width(gridWidth), horizontalArrangement = Arrangement.spacedBy(gap)) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                    Text(
                        it,
                        modifier = Modifier.width(cell),
                        textAlign = TextAlign.Center,
                        color = palette.secondary,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                    )
                }
            }
            Box(
                Modifier
                    .padding(top = 2.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Canvas(
                    Modifier
                        .width(gridWidth)
                        .height(cell * weeks + gap * (weeks - 1))
                        .pointerInput(today, weeks) {
                            detectTapGestures { pos ->
                                val step = (cell + gap).toPx()
                                val col = (pos.x / step).toInt().coerceIn(0, 6)
                                val row = (pos.y / step).toInt().coerceIn(0, weeks - 1)
                                val date = firstWeek.minusWeeks(row.toLong()).plusDays(col.toLong())
                                if (!date.isAfter(today)) onSelect(date)
                            }
                        },
                ) {
                    val c = cell.toPx()
                    val step = (cell + gap).toPx()
                    val radius = CornerRadius(c * 0.18f)
                    val size = Size(c, c)
                    for (i in paints.indices) {
                        val topLeft = Offset((i % 7) * step, (i / 7) * step)
                        val paint = paints[i]
                        if (paint == null) {
                            // Days after today: faint outline, distinct from zero days.
                            val inset = 0.75.dp.toPx()
                            drawRoundRect(
                                color = palette.border,
                                topLeft = topLeft + Offset(inset, inset),
                                size = Size(c - 2 * inset, c - 2 * inset),
                                cornerRadius = radius,
                                style = Stroke(width = 1.dp.toPx()),
                            )
                            continue
                        }
                        if (paint.left == paint.right) {
                            drawRoundRect(Color(paint.left), topLeft, size, radius)
                        } else {
                            clipRect(topLeft.x, topLeft.y, topLeft.x + c / 2, topLeft.y + c) {
                                drawRoundRect(Color(paint.left), topLeft, size, radius)
                            }
                            clipRect(topLeft.x + c / 2, topLeft.y, topLeft.x + c, topLeft.y + c) {
                                drawRoundRect(Color(paint.right), topLeft, size, radius)
                            }
                        }
                    }
                    // Selected day: outline highlight.
                    val days = java.time.temporal.ChronoUnit.DAYS.between(selected, firstWeek.plusDays(6)).toInt()
                    val row = days / 7
                    val col = selected.dayOfWeek.value % 7 // Sunday = 0
                    if (row in 0 until weeks) {
                        val w = 1.75.dp.toPx()
                        val topLeft = Offset(col * step, row * step)
                        drawRoundRect(
                            color = palette.headline,
                            topLeft = topLeft + Offset(-w / 2, -w / 2),
                            size = Size(c + w, c + w),
                            cornerRadius = CornerRadius(c * 0.22f),
                            style = Stroke(width = w),
                        )
                    }
                }
            }
        }
    }
}
