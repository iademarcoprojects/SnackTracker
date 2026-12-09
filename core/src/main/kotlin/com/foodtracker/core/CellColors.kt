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

/**
 * How one category's shades are made.
 * FADE: from the cell background toward the category color.
 * RAMP: from a "low" color (count 1) to a "high" color (4+); never mixes with the
 * background, so even a count of 1 is a full-strength color.
 */
enum class ShadeStyle { FADE, RAMP }

/** Count shown at the darkest shade; views label it "4+". */
const val COUNT_CAP = 4

data class ColorParams(
    /** Snacks color (FADE), or the high end of its ramp (RAMP). Also used for lines and buttons. */
    val snacks: Int = DEFAULT_SNACKS,
    /** Eating out color (FADE), or the high end of its ramp (RAMP). */
    val eatingOut: Int = DEFAULT_EATING_OUT,
    /** Low end of the Snacks ramp (count 1). RAMP only. */
    val snacksLow: Int = DEFAULT_SNACKS,
    /** Low end of the Eating out ramp (count 1). RAMP only. */
    val eatingOutLow: Int = DEFAULT_EATING_OUT,
    val style: ShadeStyle = ShadeStyle.FADE,
    /** "Lightest shade": how far toward the color a count of 1 goes. FADE only. */
    val tMin: Double = 0.55,
    /** β, the mix bias: 0.5 is neutral; higher pushes blends toward Snacks. */
    val bias: Double = 0.5,
    /** Extra chroma for blended colors, 0–1. */
    val vividness: Double = 0.0,
    /** "Darkest at total": in Blended mode, the total count that gets the darkest shade. */
    val tMax: Int = 6,
) {
    fun high(category: Category): Int = if (category == Category.SNACKS) snacks else eatingOut
    fun low(category: Category): Int = if (category == Category.SNACKS) snacksLow else eatingOutLow

    fun withHigh(category: Category, color: Int) =
        if (category == Category.SNACKS) copy(snacks = color) else copy(eatingOut = color)

    fun withLow(category: Category, color: Int) =
        if (category == Category.SNACKS) copy(snacksLow = color) else copy(eatingOutLow = color)

    companion object {
        // Blue and red: never relies on red-versus-green contrast.
        const val DEFAULT_SNACKS: Int = 0xFF4DA3FF.toInt()
        const val DEFAULT_EATING_OUT: Int = 0xFFFF5A5F.toInt()

        /** Light mode: pale colors deepen as counts rise (dark on a light background stands out). */
        val LIGHT_DEFAULT = ColorParams(
            snacksLow = 0xFF8FD3F4.toInt(), snacks = 0xFF1F4FBF.toInt(),      // pale sky -> deep blue
            eatingOutLow = 0xFFFFC46B.toInt(), eatingOut = 0xFFC8232C.toInt(), // amber -> deep red
            style = ShadeStyle.RAMP,
        )

        /** Dark mode: rich colors brighten as counts rise (bright on navy stands out). */
        val DARK_DEFAULT = ColorParams(
            snacksLow = 0xFF2E6FD8.toInt(), snacks = 0xFF8BE6FF.toInt(),      // strong blue -> bright cyan
            eatingOutLow = 0xFFC0333F.toInt(), eatingOut = 0xFFFFC857.toInt(), // red -> bright gold
            style = ShadeStyle.RAMP,
        )
    }
}

/** What to paint in one grid cell. In Blended mode [left] == [right]. */
data class CellPaint(val left: Int, val right: Int)

/** FADE: mix amount for one category's count n ≥ 1 (capped at 4). */
fun shadeT(n: Int, tMin: Double): Double {
    val c = min(n, COUNT_CAP)
    return tMin + (1 - tMin) * (c - 1) / (COUNT_CAP - 1).toDouble()
}

/** RAMP: position along the low→high ramp for count n ≥ 1: 0, 1/3, 2/3, 1. */
fun rampT(n: Int): Double = (min(n, COUNT_CAP) - 1) / (COUNT_CAP - 1).toDouble()

/** FADE shade of [base]: the background for 0, otherwise mixed toward [base]. */
fun categoryShade(background: Int, base: Int, n: Int, tMin: Double): Int =
    if (n <= 0) background else mixOklab(background, base, shadeT(n, tMin))

/** One category's cell color for count [n], in either style. */
fun shade(category: Category, n: Int, p: ColorParams, background: Int): Int = when {
    n <= 0 -> background
    p.style == ShadeStyle.FADE -> categoryShade(background, p.high(category), n, p.tMin)
    else -> mixOklab(p.low(category), p.high(category), rampT(n))
}

fun cellPaint(counts: Counts, mode: CellMode, p: ColorParams, background: Int): CellPaint =
    when (mode) {
        CellMode.SPLIT -> CellPaint(
            left = shade(Category.SNACKS, counts.snacks, p, background),
            right = shade(Category.EATING_OUT, counts.eatingOut, p, background),
        )
        CellMode.BLENDED -> blendedColor(counts, p, background).let { CellPaint(it, it) }
    }

fun blendedColor(counts: Counts, p: ColorParams, background: Int): Int {
    val a = counts.snacks.coerceAtLeast(0)
    val b = counts.eatingOut.coerceAtLeast(0)
    val total = a + b
    if (total == 0) return background
    // With only one category, this is exactly that category's own per-count shade.
    if (b == 0) return shade(Category.SNACKS, a, p, background)
    if (a == 0) return shade(Category.EATING_OUT, b, p, background)

    // Hue weight w: how far the blend leans toward Snacks.
    val beta = p.bias.coerceIn(0.0, 1.0)
    val wa = a * beta
    val wb = b * (1 - beta)
    val w = if (wa + wb == 0.0) 0.5 else wa / (wa + wb)

    // Depth from the total T, reaching the darkest shade at T_max.
    val tMax = p.tMax.coerceAtLeast(2)
    val depth = (min(total, tMax) - 1) / (tMax - 1).toDouble()

    return when (p.style) {
        ShadeStyle.FADE -> {
            var hue = mixOklab(p.eatingOut, p.snacks, w)
            if (p.vividness > 0) hue = boostChroma(hue, p.vividness)
            val t = p.tMin + (1 - p.tMin) * depth
            mixOklab(background, hue, t.coerceIn(0.0, 1.0))
        }
        ShadeStyle.RAMP -> {
            // Blend both ends of the two ramps, then move along the blended ramp.
            val low = mixOklab(p.eatingOutLow, p.snacksLow, w)
            val high = mixOklab(p.eatingOut, p.snacks, w)
            val c = mixOklab(low, high, depth.coerceIn(0.0, 1.0))
            if (p.vividness > 0) boostChroma(c, p.vividness) else c
        }
    }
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
