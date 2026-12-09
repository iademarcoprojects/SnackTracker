package com.foodtracker.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

/**
 * The graph's visible window. Time runs left to right with today at the right
 * edge. Days are counted backwards from today: day 0 is today, higher numbers are
 * further in the past (further left). [offset] is how many days the view has been
 * scrolled back; it never goes below 0, so the graph cannot scroll into the future.
 */
data class GraphWindow(val daysVisible: Float, val offset: Float) {
    /** Clamp to the allowed range given how many days of history exist. */
    fun clamped(totalDays: Int): GraphWindow {
        val maxDays = max(MIN_DAYS.toFloat(), totalDays.toFloat())
        val d = daysVisible.coerceIn(MIN_DAYS.toFloat(), maxDays)
        val o = offset.coerceIn(0f, max(0f, totalDays - d))
        return GraphWindow(d, o)
    }

    /**
     * Pinch zoom by [zoom] (> 1 means fingers spreading = fewer days), keeping the
     * day under the fingers ([focusFraction] of the width in from the RIGHT edge) in place.
     */
    fun zoomed(zoom: Float, focusFraction: Float, totalDays: Int): GraphWindow {
        if (zoom <= 0f) return this
        val focusDay = offset + focusFraction * daysVisible
        val newDays = (daysVisible / zoom)
            .coerceIn(MIN_DAYS.toFloat(), max(MIN_DAYS.toFloat(), totalDays.toFloat()))
        return GraphWindow(newDays, focusDay - focusFraction * newDays).clamped(totalDays)
    }

    /** Drag by [dxPx]. Dragging right (positive) reveals older days on the left. */
    fun panned(dxPx: Float, widthPx: Float, totalDays: Int): GraphWindow {
        if (widthPx <= 0f) return this
        val pxPerDay = widthPx / daysVisible
        return copy(offset = offset + dxPx / pxPerDay).clamped(totalDays)
    }

    companion object {
        const val MIN_DAYS = 7
    }
}

/** X position (px from the left) of the day [daysAgo]; today gets a half-day margin at the right. */
fun dayX(daysAgo: Int, window: GraphWindow, widthPx: Float): Float =
    widthPx - (daysAgo + 0.5f - window.offset) * (widthPx / window.daysVisible)

/** Which day (days ago) a tap at [x] px from the left lands on, never in the future. */
fun dayAtX(x: Float, window: GraphWindow, widthPx: Float): Int {
    val d = (widthPx - x) / (widthPx / window.daysVisible) + window.offset
    return max(0, d.toInt())
}

/** Y axis top: at least 4, higher if a visible value is higher. */
fun yAxisMax(visibleMax: Int): Int = max(COUNT_CAP, visibleMax)

data class AxisLabel(val daysAgo: Int, val text: String)

private val sundayFormat = DateTimeFormatter.ofPattern("MMM d", Locale.US)
private val monthFormat = DateTimeFormatter.ofPattern("MMM", Locale.US)

/**
 * Date labels for days [firstDaysAgo]..[lastDaysAgo]. A label goes on each Sunday
 * ("Dec 7") while those can sit at least [minSpacingPx] apart; otherwise on the
 * 1st of each month ("Dec"), skipping months if even those would crowd.
 */
fun axisLabels(
    today: LocalDate,
    firstDaysAgo: Int,
    lastDaysAgo: Int,
    pxPerDay: Float,
    minSpacingPx: Float,
): List<AxisLabel> {
    val from = max(0, firstDaysAgo)
    if (lastDaysAgo < from || pxPerDay <= 0f) return emptyList()
    val labels = mutableListOf<AxisLabel>()
    if (7 * pxPerDay >= minSpacingPx) {
        for (d in from..lastDaysAgo) {
            val date = today.minusDays(d.toLong())
            if (date.dayOfWeek == DayOfWeek.SUNDAY) labels += AxisLabel(d, sundayFormat.format(date))
        }
    } else {
        // Months are 28–31 days apart; use the shortest so labels never collide.
        val step = max(1, ceil(minSpacingPx / (28 * pxPerDay)).toInt())
        for (d in from..lastDaysAgo) {
            val date = today.minusDays(d.toLong())
            if (date.dayOfMonth == 1 && date.monthValue % step == 0) {
                labels += AxisLabel(d, monthFormat.format(date))
            }
        }
    }
    return labels
}

/** Number of days the graph can show: from the earliest record to today, at least a week. */
fun historyDays(today: LocalDate, earliest: LocalDate?): Int {
    if (earliest == null || !earliest.isBefore(today)) return GraphWindow.MIN_DAYS
    val days = java.time.temporal.ChronoUnit.DAYS.between(earliest, today).toInt() + 1
    return max(GraphWindow.MIN_DAYS, days)
}


/** A vertical gridline at day [daysAgo]. [strong] lines (Sundays, or month starts) are drawn a bit darker. */
data class VLine(val daysAgo: Int, val strong: Boolean)

/** Up to this many visible days (7 weeks) there is a line for every day; beyond it, one per month. */
const val DAILY_LINES_MAX_DAYS = 49

/**
 * Vertical gridlines for days [firstDaysAgo]..[lastDaysAgo]: one per day, with
 * Sundays stronger, while the window shows at most 7 weeks; otherwise one on the
 * 1st of each month.
 */
fun verticalGridLines(today: LocalDate, firstDaysAgo: Int, lastDaysAgo: Int, daysVisible: Float): List<VLine> {
    val from = max(0, firstDaysAgo)
    if (lastDaysAgo < from) return emptyList()
    val daily = daysVisible <= DAILY_LINES_MAX_DAYS
    val out = mutableListOf<VLine>()
    for (d in from..lastDaysAgo) {
        val date = today.minusDays(d.toLong())
        if (daily) out += VLine(d, strong = date.dayOfWeek == DayOfWeek.SUNDAY)
        else if (date.dayOfMonth == 1) out += VLine(d, strong = true)
    }
    return out
}
