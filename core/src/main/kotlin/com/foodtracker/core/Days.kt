package com.foodtracker.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** The two things the app counts. [key] is what is stored in the database. */
enum class Category(val key: String, val label: String) {
    SNACKS("SNACKS", "Snacks"),
    EATING_OUT("EATING_OUT", "Eating out");

    companion object {
        fun fromKey(key: String): Category? = entries.firstOrNull { it.key == key }
    }
}

/** One day's counts. A day with no taps is simply Counts(0, 0): a good day. */
data class Counts(val snacks: Int = 0, val eatingOut: Int = 0) {
    operator fun get(category: Category): Int = when (category) {
        Category.SNACKS -> snacks
        Category.EATING_OUT -> eatingOut
    }

    val total: Int get() = snacks + eatingOut

    companion object {
        val ZERO = Counts()
    }
}

const val DEFAULT_ROLLOVER_HOUR = 3

/**
 * The day a moment belongs to. A day runs from the rollover hour to the same hour
 * the next day, so with a 3 a.m. rollover a 12:30 a.m. snack counts toward the
 * previous day.
 */
fun logicalDate(now: LocalDateTime, rolloverHour: Int): LocalDate =
    now.minusHours(rolloverHour.toLong()).toLocalDate()

/** Weeks start on Sunday (fixed). */
fun weekStart(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))

/** Dates are stored as ISO text, e.g. 2026-12-08. */
fun LocalDate.toKey(): String = toString()

fun dateFromKey(key: String): LocalDate = LocalDate.parse(key)

private val summaryFormat = DateTimeFormatter.ofPattern("EEE MMM d", Locale.US)

/** "Tue Dec 8: Snacks 2 · Eating out 1" */
fun daySummary(date: LocalDate, counts: Counts): String =
    "${summaryFormat.format(date)}: Snacks ${counts.snacks} · Eating out ${counts.eatingOut}"

/** "Tue Dec 8" */
fun shortDate(date: LocalDate): String = summaryFormat.format(date)
