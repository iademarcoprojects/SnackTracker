package com.foodtracker.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class GraphTest {
    private val today = LocalDate.of(2026, 12, 9) // a Wednesday

    @Test fun `cannot scroll into the future`() {
        val w = GraphWindow(14f, 0f).panned(dxPx = -500f, widthPx = 280f, totalDays = 100)
        assertEquals(0f, w.offset, 0f)
    }

    @Test fun `dragging right scrolls back in time but not past the history`() {
        val w = GraphWindow(14f, 0f).panned(dxPx = 140f, widthPx = 280f, totalDays = 100)
        assertEquals(7f, w.offset, 1e-4f)
        val far = GraphWindow(14f, 0f).panned(dxPx = 100_000f, widthPx = 280f, totalDays = 100)
        assertEquals(86f, far.offset, 1e-4f)
    }

    @Test fun `zoom is limited to 7 days and the full history`() {
        assertEquals(7f, GraphWindow(14f, 0f).zoomed(10f, 0.5f, 100).daysVisible, 0f)
        assertEquals(100f, GraphWindow(14f, 0f).zoomed(0.01f, 0.5f, 100).daysVisible, 0f)
    }

    @Test fun `zoom keeps the day under the fingers in place`() {
        val before = GraphWindow(28f, 20f)
        val after = before.zoomed(2f, 0.5f, 200)
        assertEquals(before.offset + 0.5f * 28f, after.offset + 0.5f * after.daysVisible, 1e-4f)
    }

    @Test fun `today sits half a day from the right edge, the past to the left`() {
        val w = GraphWindow(14f, 0f)
        assertEquals(270f, dayX(0, w, 280f), 1e-4f)
        assertEquals(250f, dayX(1, w, 280f), 1e-4f)
        assertEquals(0, dayAtX(275f, w, 280f))
        assertEquals(1, dayAtX(255f, w, 280f))
        assertEquals(0, dayAtX(310f, w, 280f)) // past the right edge is still today
    }

    @Test fun `scrolling back moves older days into view`() {
        val w = GraphWindow(14f, 7f)
        assertEquals(270f, dayX(7, w, 280f), 1e-4f)
    }

    @Test fun `y axis is at least 4`() {
        assertEquals(4, yAxisMax(0))
        assertEquals(4, yAxisMax(3))
        assertEquals(7, yAxisMax(7))
    }

    @Test fun `weekly labels land on Sundays when there is room`() {
        val labels = axisLabels(today, 0, 20, pxPerDay = 20f, minSpacingPx = 14f * 2.6f)
        assertTrue(labels.isNotEmpty())
        labels.forEach { assertEquals(DayOfWeek.SUNDAY, today.minusDays(it.daysAgo.toLong()).dayOfWeek) }
        assertEquals("Dec 6", labels.first().text)
    }

    @Test fun `labels switch to months when Sundays would crowd`() {
        // 7 days * 4 px = 28 px < 36 px minimum.
        val labels = axisLabels(today, 0, 120, pxPerDay = 4f, minSpacingPx = 36f)
        assertTrue(labels.isNotEmpty())
        labels.forEach { assertEquals(1, today.minusDays(it.daysAgo.toLong()).dayOfMonth) }
        assertEquals("Dec", labels.first().text)
    }

    @Test fun `month labels never sit closer than the minimum`() {
        for (pxPerDay in listOf(0.2f, 0.5f, 1f, 3f)) {
            val labels = axisLabels(today, 0, 1500, pxPerDay, minSpacingPx = 36f)
            labels.zipWithNext().forEach { (a, b) ->
                assertTrue((b.daysAgo - a.daysAgo) * pxPerDay >= 36f)
            }
        }
    }

    @Test fun `history spans from the earliest record and is at least a week`() {
        assertEquals(7, historyDays(today, null))
        assertEquals(7, historyDays(today, today.minusDays(2)))
        assertEquals(31, historyDays(today, today.minusDays(30)))
    }

    @Test fun `sample data covers about 20 weeks and is varied`() {
        val data = sampleData(today)
        assertEquals(140, data.size)
        assertTrue(data.containsKey(today))
        assertTrue(data.values.any { it.total == 0 })
        assertTrue(data.values.any { it.snacks >= 4 })
        assertTrue(data.values.any { it.eatingOut >= 1 })
    }
}

class VerticalGridTest {
    private val today = LocalDate.of(2026, 12, 9)

    @Test fun `daily lines up to 7 weeks with Sundays stronger`() {
        val lines = verticalGridLines(today, 0, 20, daysVisible = 49f)
        assertEquals(21, lines.size)
        lines.forEach { assertEquals(today.minusDays(it.daysAgo.toLong()).dayOfWeek == DayOfWeek.SUNDAY, it.strong) }
    }

    @Test fun `monthly lines beyond 7 weeks`() {
        val lines = verticalGridLines(today, 0, 200, daysVisible = 50f)
        assertTrue(lines.isNotEmpty())
        lines.forEach { assertEquals(1, today.minusDays(it.daysAgo.toLong()).dayOfMonth) }
        assertEquals(today.minusDays(lines.first().daysAgo.toLong()), LocalDate.of(2026, 12, 1))
    }
}
