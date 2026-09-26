package com.taicedtea.timely.color

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.random.Random
import kotlin.time.Instant

/** Clients and jobs get light pastels by day and dark pastels by night. */
enum class PastelTone { Light, Dark }

/** Light from 6am up to 6pm local time, dark otherwise. */
fun pastelToneAt(now: Instant, timeZone: TimeZone): PastelTone {
    val hour = now.toLocalDateTime(timeZone).hour
    return if (hour in 6 until 18) PastelTone.Light else PastelTone.Dark
}

/**
 * A random pastel in the given tone. Hue is free; saturation and lightness stay in a band
 * that looks soft and always leaves room for readable text.
 */
fun randomPastel(tone: PastelTone, random: Random = Random): String {
    val hue = random.nextDouble(0.0, 360.0)
    val rgb = when (tone) {
        PastelTone.Light -> hslToRgb(hue, random.nextDouble(0.55, 0.75), random.nextDouble(0.76, 0.84))
        PastelTone.Dark -> hslToRgb(hue, random.nextDouble(0.22, 0.34), random.nextDouble(0.26, 0.33))
    }
    return rgb.toHex()
}

/** A new random pastel for [tone] (Shuffle). For callers that can't pass a Random, like Swift. */
fun shufflePastel(tone: PastelTone): String = randomPastel(tone)

/** Makes a color picked freely (color wheel, system picker) readable, as "#RRGGBB". */
fun readableHex(r: Int, g: Int, b: Int): String = Rgb(r, g, b).ensureReadable().toHex()

// TODO(design): preset swatches. Peach is from the Totim frames; the rest are placeholders
// chosen to avoid the app greens and the timer's red and cyan.
val LightPastels = listOf(
    "#FFB186", // Peach
    "#F6D57A", // Butter
    "#D4E27F", // Lime
    "#9CCBEB", // Sky
    "#C3B1E9", // Lilac
    "#F4A6B7", // Rose
    "#E3C9A4", // Sand
    "#9FB0C2", // Slate
)

val DarkPastels = listOf(
    "#7A4B3A", // Rust
    "#6E5B32", // Ochre
    "#4F5D3E", // Moss
    "#3E625F", // Teal
    "#3F5470", // Harbor
    "#5B4A6B", // Plum
    "#6B3E4C", // Wine
    "#404A5A", // Graphite
)
