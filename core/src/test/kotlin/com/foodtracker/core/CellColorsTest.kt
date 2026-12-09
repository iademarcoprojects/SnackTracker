package com.foodtracker.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CellColorsTest {
    private val darkBg = 0xFF1E3550.toInt()
    private val lightBg = 0xFFECEFF3.toInt()
    private val p = ColorParams()

    private fun channelDiff(x: Int, y: Int): Int =
        listOf(16, 8, 0).maxOf { abs(((x shr it) and 0xFF) - ((y shr it) and 0xFF)) }

    @Test fun `zero counts return the background in both modes and themes`() {
        for (bg in listOf(darkBg, lightBg)) {
            assertEquals(CellPaint(bg, bg), cellPaint(Counts.ZERO, CellMode.SPLIT, p, bg))
            assertEquals(CellPaint(bg, bg), cellPaint(Counts.ZERO, CellMode.BLENDED, p, bg))
        }
    }

    @Test fun `shade steps follow the formula`() {
        assertEquals(0.35, shadeT(1, 0.35), 1e-9)
        assertEquals(0.35 + 0.65 / 3, shadeT(2, 0.35), 1e-9)
        assertEquals(1.0, shadeT(4, 0.35), 1e-9)
        assertEquals(1.0, shadeT(9, 0.35), 1e-9) // 4+ is the darkest
    }

    @Test fun `count of four or more is the full color`() {
        assertEquals(p.snacks, categoryShade(darkBg, p.snacks, 4, p.tMin))
        assertEquals(p.snacks, categoryShade(darkBg, p.snacks, 12, p.tMin))
    }

    @Test fun `split mode shades each half independently`() {
        val paint = cellPaint(Counts(snacks = 2, eatingOut = 0), CellMode.SPLIT, p, darkBg)
        assertEquals(categoryShade(darkBg, p.snacks, 2, p.tMin), paint.left)
        assertEquals(darkBg, paint.right)
    }

    @Test fun `blended single category equals that category's per-count shade`() {
        for (n in 1..6) {
            assertEquals(
                categoryShade(lightBg, p.snacks, n, p.tMin),
                blendedColor(Counts(snacks = n), p, lightBg),
            )
            assertEquals(
                categoryShade(lightBg, p.eatingOut, n, p.tMin),
                blendedColor(Counts(eatingOut = n), p, lightBg),
            )
        }
    }

    @Test fun `neutral bias is symmetric`() {
        // Swapping the colors and the counts gives the same cell.
        val swapped = p.copy(snacks = p.eatingOut, eatingOut = p.snacks)
        for (a in 1..4) for (b in 1..4) {
            val x = blendedColor(Counts(a, b), p, darkBg)
            val y = blendedColor(Counts(b, a), swapped, darkBg)
            assertTrue("a=$a b=$b", channelDiff(x, y) <= 1)
        }
    }

    @Test fun `bias pushes the blend toward one color`() {
        val towardSnacks = blendedColor(Counts(2, 2), p.copy(bias = 0.9, tMax = 2), darkBg)
        val towardEating = blendedColor(Counts(2, 2), p.copy(bias = 0.1, tMax = 2), darkBg)
        // Snacks is blue: more blue, less red.
        assertTrue((towardSnacks and 0xFF) > (towardEating and 0xFF))
        assertTrue(((towardSnacks shr 16) and 0xFF) < ((towardEating shr 16) and 0xFF))
    }

    @Test fun `blended depth grows with the total`() {
        val shades = (2..6).map { blendedColor(Counts(it / 2 + it % 2, it / 2), p, lightBg) }
        // On a light background, darker shades have lower luminance.
        for (i in 1 until shades.size) assertTrue(luminance(shades[i]) < luminance(shades[i - 1]))
        assertNotEquals(shades.first(), shades.last())
    }

    @Test fun `oklab round trip is lossless within one step`() {
        for (c in listOf(darkBg, lightBg, p.snacks, p.eatingOut, 0xFF000000.toInt(), 0xFFFFFFFF.toInt())) {
            assertTrue(channelDiff(c, fromOklab(toOklab(c))) <= 1)
        }
    }

    @Test fun `vividness raises chroma without changing a gray`() {
        val gray = 0xFF808080.toInt()
        assertEquals(gray, boostChroma(gray, 1.0))
        val mixed = mixOklab(p.eatingOut, p.snacks, 0.5)
        assertNotEquals(mixed, boostChroma(mixed, 1.0))
    }
}

class RampColorsTest {
    private val bg = 0xFF1E3550.toInt()
    private val p = ColorParams.DARK_DEFAULT

    private fun channelDiff(x: Int, y: Int): Int =
        listOf(16, 8, 0).maxOf { kotlin.math.abs(((x shr it) and 0xFF) - ((y shr it) and 0xFF)) }

    @Test fun `ramp runs from the low color at 1 to the high color at 4+`() {
        assertEquals(p.snacksLow or (0xFF shl 24), shade(Category.SNACKS, 1, p, bg))
        assertEquals(p.snacks, shade(Category.SNACKS, 4, p, bg))
        assertEquals(p.snacks, shade(Category.SNACKS, 9, p, bg))
        assertEquals(p.eatingOutLow, shade(Category.EATING_OUT, 1, p, bg))
        assertEquals(bg, shade(Category.EATING_OUT, 0, p, bg))
    }

    @Test fun `ramp never mixes with the background`() {
        val other = 0xFFFFFFFF.toInt()
        for (n in 1..5) assertEquals(shade(Category.SNACKS, n, p, bg), shade(Category.SNACKS, n, p, other))
    }

    @Test fun `ramp zero counts give the background in both modes`() {
        assertEquals(CellPaint(bg, bg), cellPaint(Counts.ZERO, CellMode.SPLIT, p, bg))
        assertEquals(CellPaint(bg, bg), cellPaint(Counts.ZERO, CellMode.BLENDED, p, bg))
    }

    @Test fun `ramp blended single category equals the per-count shade`() {
        for (n in 1..6) {
            assertEquals(shade(Category.SNACKS, n, p, bg), blendedColor(Counts(snacks = n), p, bg))
            assertEquals(shade(Category.EATING_OUT, n, p, bg), blendedColor(Counts(eatingOut = n), p, bg))
        }
    }

    @Test fun `ramp neutral bias is symmetric`() {
        val swapped = p.copy(
            snacks = p.eatingOut, eatingOut = p.snacks,
            snacksLow = p.eatingOutLow, eatingOutLow = p.snacksLow,
        )
        for (a in 1..4) for (b in 1..4) {
            assertTrue(channelDiff(blendedColor(Counts(a, b), p, bg), blendedColor(Counts(b, a), swapped, bg)) <= 1)
        }
    }

    @Test fun `split mode uses each category's own ramp`() {
        val paint = cellPaint(Counts(snacks = 4, eatingOut = 1), CellMode.SPLIT, p, bg)
        assertEquals(p.snacks, paint.left)
        assertEquals(p.eatingOutLow, paint.right)
    }

    @Test fun `default ramps get brighter in dark mode and deeper in light mode`() {
        for (c in Category.entries) {
            val d = ColorParams.DARK_DEFAULT
            assertTrue(luminance(shade(c, 4, d, bg)) > luminance(shade(c, 1, d, bg)))
            val l = ColorParams.LIGHT_DEFAULT
            assertTrue(luminance(shade(c, 4, l, bg)) < luminance(shade(c, 1, l, bg)))
        }
    }
}
