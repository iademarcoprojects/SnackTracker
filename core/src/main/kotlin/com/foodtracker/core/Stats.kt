package com.foodtracker.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** The small summary shown beside the grid. */
data class Stats(
    /** Totals for the 7 days ending on the reference day. */
    val last7: Counts,
    /** Totals for the 7 days before that. */
    val prior7: Counts,
    /** Days since the last day with a snack; 0 = today had one; null = none on record. */
    val daysSinceSnack: Int?,
    /** Days since the last day eating out; same rules. */
    val daysSinceEatingOut: Int?,
    /** Days with no taps at all within [window30] days. */
    val goodDays: Int,
    /** How many of the last 30 days are on record (fewer while the app is new). */
    val window30: Int,
)

fun sumCounts(counts: Map<LocalDate, Counts>, from: LocalDate, to: LocalDate): Counts {
    var s = 0
    var e = 0
    var d = from
    while (!d.isAfter(to)) {
        counts[d]?.let { s += it.snacks; e += it.eatingOut }
        d = d.plusDays(1)
    }
    return Counts(s, e)
}

/**
 * Stats as of [today]. History starts at the earliest record: days before the app
 * was used are not counted as good days.
 */
fun computeStats(counts: Map<LocalDate, Counts>, today: LocalDate): Stats {
    val earliest = counts.keys.filter { !it.isAfter(today) }.minOrNull()

    fun daysSince(category: Category): Int? {
        val last = counts.entries
            .filter { it.value[category] > 0 && !it.key.isAfter(today) }
            .maxOfOrNull { it.key } ?: return null
        return ChronoUnit.DAYS.between(last, today).toInt()
    }

    var good = 0
    var window = 0
    if (earliest != null) {
        val start = maxOf(today.minusDays(29), earliest)
        var d = start
        while (!d.isAfter(today)) {
            window++
            if ((counts[d] ?: Counts.ZERO).total == 0) good++
            d = d.plusDays(1)
        }
    }

    return Stats(
        last7 = sumCounts(counts, today.minusDays(6), today),
        prior7 = sumCounts(counts, today.minusDays(13), today.minusDays(7)),
        daysSinceSnack = daysSince(Category.SNACKS),
        daysSinceEatingOut = daysSince(Category.EATING_OUT),
        goodDays = good,
        window30 = window,
    )
}
