package com.foodtracker.core

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.random.Random

/**
 * Varied, realistic-looking counts for about [weeks] weeks ending today, for
 * checking the layout. Includes good stretches, bad days and a few 4+ days.
 */
fun sampleData(today: LocalDate, weeks: Int = 20, seed: Int = 42): Map<LocalDate, Counts> {
    val rnd = Random(seed)
    val out = LinkedHashMap<LocalDate, Counts>()
    val days = weeks * 7
    for (i in 0 until days) {
        val date = today.minusDays(i.toLong())
        val weekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
        // A few "good weeks" with fewer snacks.
        val goodWeek = (i / 7) % 5 == 2
        val snacks = pick(rnd, if (goodWeek) intArrayOf(80, 15, 5, 0, 0) else intArrayOf(35, 30, 18, 10, 7))
        val eatingOut = pick(rnd, if (weekend) intArrayOf(35, 45, 15, 5, 0) else intArrayOf(65, 30, 5, 0, 0))
        out[date] = Counts(snacks = if (snacks == 4 && rnd.nextBoolean()) 5 else snacks, eatingOut = eatingOut)
    }
    return out
}

/** Picks 0..weights.lastIndex with the given percentage weights. */
private fun pick(rnd: Random, weights: IntArray): Int {
    var r = rnd.nextInt(weights.sum())
    for (i in weights.indices) {
        if (r < weights[i]) return i
        r -= weights[i]
    }
    return weights.lastIndex
}
