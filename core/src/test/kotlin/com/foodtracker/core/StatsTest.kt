package com.foodtracker.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StatsTest {
    private val today = LocalDate.of(2026, 12, 9)
    private fun ago(n: Long) = today.minusDays(n)

    @Test fun `no data gives empty stats`() {
        val s = computeStats(emptyMap(), today)
        assertEquals(Counts.ZERO, s.last7)
        assertNull(s.daysSinceSnack)
        assertNull(s.daysSinceEatingOut)
        assertEquals(0, s.window30)
    }

    @Test fun `last 7 and prior 7 days are separate`() {
        val data = mapOf(ago(0) to Counts(1, 0), ago(6) to Counts(2, 1), ago(7) to Counts(5, 0), ago(13) to Counts(0, 2), ago(14) to Counts(9, 9))
        val s = computeStats(data, today)
        assertEquals(Counts(3, 1), s.last7)
        assertEquals(Counts(5, 2), s.prior7)
    }

    @Test fun `days since counts from the most recent day with that category`() {
        val data = mapOf(ago(3) to Counts(1, 0), ago(10) to Counts(2, 1), ago(0) to Counts(0, 0))
        val s = computeStats(data, today)
        assertEquals(3, s.daysSinceSnack)
        assertEquals(10, s.daysSinceEatingOut)
        assertEquals(0, computeStats(mapOf(today to Counts(1, 0)), today).daysSinceSnack)
    }

    @Test fun `good days only count from the first record`() {
        // Started 5 days ago; 2 of the 5 days had taps.
        val data = mapOf(ago(4) to Counts(1, 0), ago(1) to Counts(0, 1))
        val s = computeStats(data, today)
        assertEquals(5, s.window30)
        assertEquals(3, s.goodDays)
    }

    @Test fun `good days window is capped at 30`() {
        val data = mapOf(ago(100) to Counts(1, 0))
        val s = computeStats(data, today)
        assertEquals(30, s.window30)
        assertEquals(30, s.goodDays)
    }
}
