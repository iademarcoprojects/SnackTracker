package com.foodtracker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foodtracker.core.COUNT_CAP
import com.foodtracker.core.Category
import com.foodtracker.core.CellMode
import com.foodtracker.core.CellPaint
import com.foodtracker.core.ColorParams
import com.foodtracker.core.Counts
import com.foodtracker.core.ShadeStyle
import com.foodtracker.core.cellPaint
import com.foodtracker.core.shade

private data class PickTarget(val category: Category, val low: Boolean)

private fun countText(n: Int) = if (n >= COUNT_CAP) "$COUNT_CAP+" else "$n"

/**
 * The color tuner: two category swatches with simulated counts, the cell they
 * produce together, and the shade controls. [theme] is the palette being edited,
 * so the swatches sit on that theme's own panel and empty-cell colors.
 */
@Composable
fun ColorTuner(
    params: ColorParams,
    mode: CellMode,
    theme: AppPalette,
    onChange: (ColorParams) -> Unit,
) {
    val p = LocalPalette.current
    var snackCount by remember { mutableIntStateOf(2) }
    var eatCount by remember { mutableIntStateOf(1) }
    var picking by remember { mutableStateOf<PickTarget?>(null) }
    val bg = theme.emptyCell.toArgb()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Segmented(
            options = listOf(ShadeStyle.RAMP to "Two-color ramp", ShadeStyle.FADE to "Fade"),
            selected = params.style,
            onSelect = { onChange(params.copy(style = it)) },
        )
        Text(
            if (params.style == ShadeStyle.RAMP) {
                "Each category runs from its Low color (1 tap) to its High color (4+)."
            } else {
                "Each category fades from the empty-cell color toward its color."
            },
            color = p.secondary,
            fontSize = 14.sp,
        )

        // Swatches shown on the edited theme's own panel.
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = theme.panel,
            border = BorderStroke(1.dp, theme.border),
        ) {
            Row(
                Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CategoryColumn(
                    category = Category.SNACKS,
                    params = params,
                    count = snackCount,
                    theme = theme,
                    onCount = { snackCount = it },
                    onPick = { picking = it },
                    modifier = Modifier.weight(1f),
                )
                Column(
                    Modifier.weight(0.8f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Both", color = theme.secondary, fontSize = 14.sp)
                    CellSwatch(cellPaint(Counts(snackCount, eatCount), mode, params, bg), 64.dp)
                    Text(
                        "${countText(snackCount)} + ${countText(eatCount)}\n" +
                            if (mode == CellMode.SPLIT) "Split" else "Blended",
                        color = theme.secondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                CategoryColumn(
                    category = Category.EATING_OUT,
                    params = params,
                    count = eatCount,
                    theme = theme,
                    onCount = { eatCount = it },
                    onPick = { picking = it },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        LabeledSlider(
            label = "Mix bias",
            valueText = when {
                params.bias < 0.45 -> "toward Eating out"
                params.bias > 0.55 -> "toward Snacks"
                else -> "even"
            },
            value = params.bias.toFloat(),
            range = 0f..1f,
            onChange = { onChange(params.copy(bias = it.toDouble())) },
        )
        if (params.style == ShadeStyle.FADE) {
            LabeledSlider(
                label = "Lightest shade",
                valueText = "${(params.tMin * 100).toInt()}%",
                value = params.tMin.toFloat(),
                range = 0.1f..0.9f,
                onChange = { onChange(params.copy(tMin = it.toDouble())) },
            )
        }
        IntSlider(
            label = "Darkest at total (Blended)",
            valueText = "${params.tMax}",
            value = params.tMax,
            range = 2..8,
            onChange = { onChange(params.copy(tMax = it)) },
        )
        LabeledSlider(
            label = "Mix vividness",
            valueText = "${(params.vividness * 100).toInt()}%",
            value = params.vividness.toFloat(),
            range = 0f..1f,
            onChange = { onChange(params.copy(vividness = it.toDouble())) },
        )
    }

    picking?.let { target ->
        val initial = if (target.low) params.low(target.category) else params.high(target.category)
        val which = when {
            params.style == ShadeStyle.FADE -> ""
            target.low -> " — low (1)"
            else -> " — high (4+)"
        }
        ColorPickerDialog(
            title = target.category.label + which,
            initial = initial,
            onPick = { c ->
                onChange(if (target.low) params.withLow(target.category, c) else params.withHigh(target.category, c))
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

@Composable
private fun CategoryColumn(
    category: Category,
    params: ColorParams,
    count: Int,
    theme: AppPalette,
    onCount: (Int) -> Unit,
    onPick: (PickTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = theme.emptyCell.toArgb()
    val shown = shade(category, count, params, bg)
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(category.label, color = theme.headline, fontSize = 14.sp, maxLines = 1)
        CellSwatch(CellPaint(shown, shown), 64.dp)
        Text("Count ${countText(count)}", color = theme.secondary, fontSize = 13.sp)
        // Simulated tap count, 1 to 4+.
        androidx.compose.material3.Slider(
            value = count.toFloat(),
            onValueChange = { onCount(Math.round(it)) },
            valueRange = 1f..COUNT_CAP.toFloat(),
            steps = COUNT_CAP - 2,
        )
        if (params.style == ShadeStyle.RAMP) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ColorChip("Low", params.low(category), theme) { onPick(PickTarget(category, low = true)) }
                ColorChip("High", params.high(category), theme) { onPick(PickTarget(category, low = false)) }
            }
        } else {
            ColorChip("Color", params.high(category), theme) { onPick(PickTarget(category, low = false)) }
        }
    }
}

/** A tappable color sample with a label underneath. */
@Composable
private fun ColorChip(label: String, color: Int, theme: AppPalette, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(color))
                .border(1.dp, theme.border, RoundedCornerShape(6.dp)),
        )
        Text(label, color = theme.secondary, fontSize = 12.sp)
    }
}

/** One grid cell drawn large: split halves or a single blended color. */
@Composable
fun CellSwatch(paint: CellPaint, size: Dp) {
    Canvas(Modifier.size(size)) { drawCell(paint, Offset.Zero, this.size.width) }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCell(paint: CellPaint, topLeft: Offset, c: Float) {
    val r = CornerRadius(c * 0.18f)
    val s = Size(c, c)
    if (paint.left == paint.right) {
        drawRoundRect(Color(paint.left), topLeft, s, r)
    } else {
        clipRect(topLeft.x, topLeft.y, topLeft.x + c / 2, topLeft.y + c) { drawRoundRect(Color(paint.left), topLeft, s, r) }
        clipRect(topLeft.x + c / 2, topLeft.y, topLeft.x + c, topLeft.y + c) { drawRoundRect(Color(paint.right), topLeft, s, r) }
    }
}

/**
 * Every combination from 0 to 4+ of each category: rows are Snacks, columns are
 * Eating out. The top row and left column are the single-category cells.
 */
@Composable
fun PreviewMatrix(title: String, params: ColorParams, mode: CellMode, theme: AppPalette, modifier: Modifier = Modifier) {
    val bg = theme.emptyCell.toArgb()
    val paints = remember(params, mode, bg) {
        List(25) { i -> cellPaint(Counts(snacks = i / 5, eatingOut = i % 5), mode, params, bg) }
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = theme.panel,
        border = BorderStroke(1.dp, theme.border),
    ) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = theme.secondary, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(110.dp),
            ) {
                val gap = 3.dp.toPx()
                val c = minOf((size.width - 4 * gap) / 5, (size.height - 4 * gap) / 5)
                val left = (size.width - (5 * c + 4 * gap)) / 2
                for (i in paints.indices) {
                    val topLeft = Offset(left + (i % 5) * (c + gap), (i / 5) * (c + gap))
                    drawCell(paints[i], topLeft, c)
                }
            }
        }
    }
}

/** Caption for the preview matrices. */
@Composable
fun PreviewLegend() {
    Text(
        "Rows: Snacks 0 → 4+ going down. Columns: Eating out 0 → 4+ going across.",
        color = LocalPalette.current.secondary,
        fontSize = 13.sp,
    )
}
