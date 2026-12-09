package com.foodtracker.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class DaysTest {
    @Test fun `after midnight but before rollover counts toward the previous day`() {
        val t = LocalDateTime.of(2026, 12, 9, 0, 30)
        assertEquals(LocalDate.of(2026, 12, 8), logicalDate(t, 3))
    }

    @Test fun `at the rollover hour the new day starts`() {
        assertEquals(LocalDate.of(2026, 12, 9), logicalDate(LocalDateTime.of(2026, 12, 9, 3, 0), 3))
        assertEquals(LocalDate.of(2026, 12, 8), logicalDate(LocalDateTime.of(2026, 12, 9, 2, 59), 3))
    }

    @Test fun `rollover hour zero means plain midnight`() {
        assertEquals(LocalDate.of(2026, 12, 9), logicalDate(LocalDateTime.of(2026, 12, 9, 0, 0), 0))
    }

    @Test fun `rollover crosses month and year boundaries`() {
        assertEquals(LocalDate.of(2026, 12, 31), logicalDate(LocalDateTime.of(2027, 1, 1, 1, 0), 3))
    }

    @Test fun `weeks start on Sunday`() {
        // 2026-12-08 is a Tuesday; that week's Sunday is 2026-12-06.
        assertEquals(LocalDate.of(2026, 12, 6), weekStart(LocalDate.of(2026, 12, 8)))
        assertEquals(LocalDate.of(2026, 12, 6), weekStart(LocalDate.of(2026, 12, 6)))
        assertEquals(LocalDate.of(2026, 12, 6), weekStart(LocalDate.of(2026, 12, 12)))
    }

    @Test fun `summary text matches the spec`() {
        assertEquals(
            "Tue Dec 8: Snacks 2 · Eating out 1",
            daySummary(LocalDate.of(2026, 12, 8), Counts(2, 1)),
        )
    }

    @Test fun `date keys round trip`() {
        val d = LocalDate.of(2026, 3, 5)
        assertEquals("2026-03-05", d.toKey())
        assertEquals(d, dateFromKey(d.toKey()))
    }
}
