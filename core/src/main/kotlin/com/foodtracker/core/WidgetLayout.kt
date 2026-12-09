package com.foodtracker.core

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** The widget never draws more weeks than this, to keep it light for the launcher. */
const val WIDGET_MAX_WEEKS = 25

/** Sizes in dp for the widget's mini grid. */
data class WidgetLayout(
    val padding: Float,
    val cell: Float,
    val gap: Float,
    val weeks: Int,
    val showHeader: Boolean,
) {
    val gridWidth: Float get() = 7 * cell + 6 * gap
}

const val WIDGET_HEADER_DP = 12f

/**
 * Always 7 columns, current week on top. Cells start at 14 dp and shrink to fit
 * the width; the number of weeks is however many fit the height. The day-letter
 * header appears only when there is room for it.
 */
fun widgetLayout(widthDp: Float, heightDp: Float, maxWeeks: Int): WidgetLayout {
    val padding = if (min(widthDp, heightDp) < 90f) 4f else 8f
    val innerW = max(1f, widthDp - 2 * padding - 2f) // 2 dp for the 1 dp border
    val innerH = max(1f, heightDp - 2 * padding - 2f)
    val gap = (innerW / 7f * 0.16f).coerceIn(1f, 3f)
    val cell = min(14f, (innerW - 6 * gap) / 7f).coerceAtLeast(2f)
    val header = cell >= 8f && innerH >= WIDGET_HEADER_DP + 2f + 4 * (cell + gap)
    val avail = innerH - if (header) WIDGET_HEADER_DP + 2f else 0f
    val weeks = floor((avail + gap) / (cell + gap)).toInt()
        .coerceIn(1, max(1, min(maxWeeks, WIDGET_MAX_WEEKS)))
    return WidgetLayout(padding, cell, gap, weeks, header)
}
