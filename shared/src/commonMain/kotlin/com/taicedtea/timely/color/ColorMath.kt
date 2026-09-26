package com.taicedtea.timely.color

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/** A plain sRGB color, 0–255 per channel. Kept UI-agnostic so the contrast rules can be unit-tested. */
data class Rgb(val r: Int, val g: Int, val b: Int) {
    fun toHex(): String = "#" + listOf(r, g, b).joinToString("") { it.toString(16).padStart(2, '0') }.uppercase()

    companion object {
        /** "#FFB186" → Rgb, or null if it isn't a #RRGGBB value. */
        fun fromHex(hex: String): Rgb? {
            val value = hex.trim().removePrefix("#")
            if (value.length != 6) return null
            val n = value.toIntOrNull(16) ?: return null
            return Rgb((n shr 16) and 0xFF, (n shr 8) and 0xFF, n and 0xFF)
        }
    }
}

/** The two text colors used everywhere, sampled from the frames. */
val Ink = Rgb(0x1C, 0x1C, 0x1C)
val Paper = Rgb(0xFA, 0xF9, 0xF6)

/** WCAG AA minimum for normal-size text. Large bold text only needs 3:1, but aiming for 4.5 everywhere keeps it simple. */
const val MinTextContrast = 4.5

/** WCAG relative luminance, 0 (black) to 1 (white). */
fun Rgb.luminance(): Double {
    fun channel(c: Int): Double {
        val s = c / 255.0
        return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
}

/** WCAG contrast ratio, from 1 (none) to 21 (black on white). */
fun contrast(a: Rgb, b: Rgb): Double {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

/** [top] drawn at [alpha] over [bottom], the same way the screen composites a translucent color. */
fun blend(top: Rgb, bottom: Rgb, alpha: Float): Rgb {
    fun mix(t: Int, b: Int) = (t * alpha + b * (1 - alpha)).roundToInt()
    return Rgb(mix(top.r, bottom.r), mix(top.g, bottom.g), mix(top.b, bottom.b))
}

/** True when dark ink reads better than light paper on this color. */
fun Rgb.isLight(): Boolean = contrast(Ink, this) >= contrast(Paper, this)

/** Ink on light colors, paper on dark ones: whichever contrasts more. */
fun readableTextOn(background: Rgb): Rgb = if (background.isLight()) Ink else Paper

/**
 * The frames soften secondary text with transparency (e.g. 67% ink). This returns the
 * [preferred] alpha when that's readable, or raises it just enough to reach [minContrast].
 */
fun readableAlpha(
    text: Rgb,
    background: Rgb,
    preferred: Float,
    minContrast: Double = MinTextContrast,
): Float {
    var alpha = preferred
    while (alpha < 1f && contrast(blend(text, background, alpha), background) < minContrast) {
        alpha = (alpha + 0.01f).coerceAtMost(1f)
    }
    return alpha
}

/**
 * The lighter band behind job rows and text boxes. On light colors it's the frame's
 * 53% step toward white. On dark colors it's a smaller step (up to 12%), backed off
 * as needed so light text still clears [MinTextContrast] on it.
 */
fun Rgb.band(): Rgb {
    val white = Rgb(255, 255, 255)
    if (isLight()) return blend(white, this, 0.53f)
    var step = 0.12f
    while (step > 0f && contrast(Paper, blend(white, this, step)) < MinTextContrast) {
        step -= 0.01f
    }
    return blend(white, this, step.coerceAtLeast(0f))
}

/** HSL (hue 0–360, saturation and lightness 0–1) → sRGB. */
fun hslToRgb(hue: Double, saturation: Double, lightness: Double): Rgb {
    val c = (1 - abs(2 * lightness - 1)) * saturation
    val hPrime = (hue % 360) / 60
    val x = c * (1 - abs(hPrime % 2 - 1))
    val (r1, g1, b1) = when (hPrime.toInt()) {
        0 -> Triple(c, x, 0.0)
        1 -> Triple(x, c, 0.0)
        2 -> Triple(0.0, c, x)
        3 -> Triple(0.0, x, c)
        4 -> Triple(x, 0.0, c)
        else -> Triple(c, 0.0, x)
    }
    val m = lightness - c / 2
    fun to255(v: Double) = ((v + m) * 255).roundToInt().coerceIn(0, 255)
    return Rgb(to255(r1), to255(g1), to255(b1))
}

/** sRGB → HSL (hue 0–360, saturation and lightness 0–1). */
fun Rgb.toHsl(): Triple<Double, Double, Double> {
    val rf = r / 255.0
    val gf = g / 255.0
    val bf = b / 255.0
    val max = maxOf(rf, gf, bf)
    val min = minOf(rf, gf, bf)
    val lightness = (max + min) / 2
    if (max == min) return Triple(0.0, 0.0, lightness)
    val d = max - min
    val saturation = d / (1 - abs(2 * lightness - 1))
    val hue = when (max) {
        rf -> 60 * (((gf - bf) / d).mod(6.0))
        gf -> 60 * ((bf - rf) / d + 2)
        else -> 60 * ((rf - gf) / d + 4)
    }
    return Triple(hue, saturation, lightness)
}

/**
 * Nudges a custom color just enough that text on it reaches [MinTextContrast].
 * Mid-tones (where neither ink nor paper quite reaches 4.5:1) are moved lighter or darker,
 * whichever direction they already lean, keeping the hue. Colors that already pass are unchanged.
 */
fun Rgb.ensureReadable(): Rgb {
    if (contrast(readableTextOn(this), this) >= MinTextContrast) return this
    val (hue, saturation, lightness) = toHsl()
    val step = if (isLight()) 0.01 else -0.01
    var l = lightness
    var candidate = this
    while (l in 0.0..1.0 && contrast(readableTextOn(candidate), candidate) < MinTextContrast) {
        l += step
        candidate = hslToRgb(hue, saturation, l.coerceIn(0.0, 1.0))
    }
    return candidate
}

/**
 * A deeper shade of a color, for action bars on that color (SUBMIT, ADD): darker on light
 * colors, lighter on dark ones, so the bar stays in the client's or job's palette but stands
 * apart from the screen. Nudged if needed so its label stays readable.
 */
fun Rgb.accent(): Rgb {
    val shade = if (isLight()) blend(Rgb(0, 0, 0), this, 0.2f) else blend(Rgb(255, 255, 255), this, 0.16f)
    return shade.ensureReadable()
}
