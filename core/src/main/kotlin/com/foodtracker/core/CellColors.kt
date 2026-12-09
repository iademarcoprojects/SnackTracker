package com.foodtracker.core

import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The one color function used by the grid, the widget and the settings previews,
 * so they always match. Colors are packed ARGB ints (the same format Android uses).
 * All mixing happens in OKLab, which keeps blends from turning muddy gray.
 */

enum class CellMode { SPLIT, BLENDED }

/** Count shown at the darkest shade; views label it "4+". */
const val COUNT_CAP = 4

data class ColorParams(
    val snacks: Int = DEFAULT_SNACKS,
    val eatingOut: Int = DEFAULT_EATING_OUT,
    /** "Lightest shade": how far toward the color a count of 1 goes. */
    val tMin: Double = 0.35,
    /** β, the mix bias: 0.5 is neutral; higher pushes blends toward Snacks. */
    val bias: Double = 0.5,
    /** Extra chroma for blended colors, 0–1. */
    val vividness: Double = 0.0,
    /** "Darkest at total": in Blended mode, the total count that gets the darkest shade. */
    val tMax: Int = 6,
) {
    companion object {
        // Blue and red: never relies on red-versus-green contrast.
        const val DEFAULT_SNACKS: Int = 0xFF3B82F6.toInt()
        const val DEFAULT_EATING_OUT: Int = 0xFFE5484D.toInt()
    }
}

/** What to paint in one grid cell. In Blended mode [left] == [right]. */
data class CellPaint(val left: Int, val right: Int)

/** Mix amount for one category's count n ≥ 1 (capped at 4). */
fun shadeT(n: Int, tMin: Double): Double {
    val c = min(n, COUNT_CAP)
    return tMin + (1 - tMin) * (c - 1) / (COUNT_CAP - 1).toDouble()
}

/** One category's cell color: the background for 0, otherwise a shade of [base]. */
fun categoryShade(background: Int, base: Int, n: Int, tMin: Double): Int =
    if (n <= 0) background else mixOklab(background, base, shadeT(n, tMin))

fun cellPaint(counts: Counts, mode: CellMode, p: ColorParams, background: Int): CellPaint =
    when (mode) {
        CellMode.SPLIT -> CellPaint(
            left = categoryShade(background, p.snacks, counts.snacks, p.tMin),
            right = categoryShade(background, p.eatingOut, counts.eatingOut, p.tMin),
        )
        CellMode.BLENDED -> blendedColor(counts, p, background).let { CellPaint(it, it) }
    }

fun blendedColor(counts: Counts, p: ColorParams, background: Int): Int {
    val a = counts.snacks.coerceAtLeast(0)
    val b = counts.eatingOut.coerceAtLeast(0)
    val total = a + b
    if (total == 0) return background
    // With only one category, this is exactly that category's own per-count shade.
    if (b == 0) return categoryShade(background, p.snacks, a, p.tMin)
    if (a == 0) return categoryShade(background, p.eatingOut, b, p.tMin)

    val beta = p.bias.coerceIn(0.0, 1.0)
    val wa = a * beta
    val wb = b * (1 - beta)
    val w = if (wa + wb == 0.0) 0.5 else wa / (wa + wb)
    var hue = mixOklab(p.eatingOut, p.snacks, w)
    if (p.vividness > 0) hue = boostChroma(hue, p.vividness)

    val tMax = p.tMax.coerceAtLeast(2)
    val t = p.tMin + (1 - p.tMin) * (min(total, tMax) - 1) / (tMax - 1).toDouble()
    return mixOklab(background, hue, t.coerceIn(0.0, 1.0))
}

// ---- OKLab ---------------------------------------------------------------

internal data class Lab(val l: Double, val a: Double, val b: Double)

private fun srgbToLinear(c: Double): Double =
    if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

private fun linearToSrgb(c: Double): Double =
    if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1 / 2.4) - 0.055

internal fun toOklab(argb: Int): Lab {
    val r = srgbToLinear(((argb shr 16) and 0xFF) / 255.0)
    val g = srgbToLinear(((argb shr 8) and 0xFF) / 255.0)
    val b = srgbToLinear((argb and 0xFF) / 255.0)
    val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
    val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
    val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
    return Lab(
        0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
        1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
        0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s,
    )
}

internal fun fromOklab(lab: Lab, alpha: Int = 0xFF): Int {
    val l = (lab.l + 0.3963377774 * lab.a + 0.2158037573 * lab.b).pow(3)
    val m = (lab.l - 0.1055613458 * lab.a - 0.0638541728 * lab.b).pow(3)
    val s = (lab.l - 0.0894841775 * lab.a - 1.2914855480 * lab.b).pow(3)
    val r = 4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s
    val g = -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s
    val b = -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s
    fun ch(v: Double) = (linearToSrgb(v.coerceIn(0.0, 1.0)) * 255).roundToInt().coerceIn(0, 255)
    return (alpha shl 24) or (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
}

/** Interpolate from [from] (t = 0) to [to] (t = 1) in OKLab. */
fun mixOklab(from: Int, to: Int, t: Double): Int {
    if (t <= 0.0) return from or (0xFF shl 24)
    if (t >= 1.0) return to or (0xFF shl 24)
    val x = toOklab(from)
    val y = toOklab(to)
    return fromOklab(Lab(x.l + (y.l - x.l) * t, x.a + (y.a - x.a) * t, x.b + (y.b - x.b) * t))
}

/** Raise chroma in OKLCH by up to +60% at amount = 1, keeping lightness and hue. */
fun boostChroma(argb: Int, amount: Double): Int {
    val lab = toOklab(argb)
    val c = hypot(lab.a, lab.b)
    if (c < 1e-6) return argb
    val h = atan2(lab.b, lab.a)
    val boosted = c * (1 + 0.6 * amount.coerceIn(0.0, 1.0))
    return fromOklab(Lab(lab.l, boosted * cos(h), boosted * sin(h)))
}

/** Relative luminance, for choosing black or white text on a colored button. */
fun luminance(argb: Int): Double {
    val r = srgbToLinear(((argb shr 16) and 0xFF) / 255.0)
    val g = srgbToLinear(((argb shr 8) and 0xFF) / 255.0)
    val b = srgbToLinear((argb and 0xFF) / 255.0)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
}
