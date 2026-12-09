package com.foodtracker.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLayoutTest {
    @Test fun `wide widget keeps 14 dp cells`() {
        val l = widgetLayout(250f, 300f, 45)
        assertEquals(14f, l.cell, 0f)
        assertTrue(l.showHeader)
    }

    @Test fun `narrow widget shrinks cells to fit the width`() {
        val l = widgetLayout(80f, 200f, 45)
        assertTrue(l.cell < 14f)
        assertTrue(l.gridWidth <= 80f - 2 * l.padding - 2f + 0.01f)
    }

    @Test fun `weeks fill the height`() {
        val short = widgetLayout(120f, 120f, 45)
        val tall = widgetLayout(120f, 400f, 45)
        assertTrue(tall.weeks > short.weeks)
        // Everything fits vertically.
        for (l in listOf(short, tall)) {
            val used = l.weeks * l.cell + (l.weeks - 1) * l.gap + if (l.showHeader) WIDGET_HEADER_DP + 2f else 0f
            assertTrue(used <= (if (l === short) 120f else 400f) - 2 * l.padding - 2f + 0.01f)
        }
    }

    @Test fun `weeks are capped by the setting and the widget limit`() {
        assertEquals(10, widgetLayout(150f, 1000f, 10).weeks)
        assertEquals(WIDGET_MAX_WEEKS, widgetLayout(150f, 2000f, 104).weeks)
    }

    @Test fun `tiny 40 dp widget still shows at least one week without a header`() {
        val l = widgetLayout(40f, 40f, 45)
        assertTrue(l.weeks >= 1)
        assertFalse(l.showHeader)
    }
}
