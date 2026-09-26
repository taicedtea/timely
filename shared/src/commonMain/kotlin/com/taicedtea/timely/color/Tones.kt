package com.taicedtea.timely.color

/**
 * The colors each screen is painted with, worked out from a client's or job's color. Kept here
 * (as plain Rgb plus alphas) so Compose and SwiftUI paint exactly the same, readable colors.
 */

/** Fixed colors that aren't from the day/night palette or a client/job. */
object FixedColors {
    val DeleteText = Rgb(0xA8, 0x32, 0x2D) // "Delete" on paper (the END red is too light for text: 2.9:1)
    val EndRed = Rgb(0xE6, 0x76, 0x76)     // Timer END bar and "Hold to end"
    val TimerCyan = Rgb(0xAE, 0xEC, 0xEF)  // Timer circle
}

/**
 * How strongly text shows on a background. The frames use full ink for body text
 * and lighter ink for big titles and secondary lines.
 */
object Emphasis {
    const val Full = 1f
    const val Title = 0.76f    // Client name title, date line
    const val Wordmark = 0.73f // "Timely" on Home
    const val Muted = 0.67f    // "Jobs" header, descriptions, hours
    const val Faint = 0.33f    // Idle 00:00:00 on the Home panel
}

/** Paper, as a hex string: the default for screens whose color hasn't loaded yet. */
const val PaperHex = "#FAF9F6"

/** A color drawn at some opacity. */
data class Tone(val rgb: Rgb, val alpha: Float = 1f)

/**
 * One surface tinted by a client or job. Text is ink or paper, whichever reads, and the softer
 * title/muted alphas are raised if needed so everything stays at 4.5:1 or better.
 */
data class SurfaceTones(
    val background: Rgb,
    val text: Rgb,
    val titleAlpha: Float,
    val mutedAlpha: Float,
) {
    /** Dark text means a light surface, which wants dark status bar icons. */
    val isLight: Boolean get() = text == Ink
}

/** A screen filled with [hex] (e.g. Client Detail in the client's color). */
fun surfaceTones(hex: String): SurfaceTones = surfaceTones(hex.toRgbOrPaper())

/** The lighter band of [hex] (job rows, text boxes). */
fun bandTones(hex: String): SurfaceTones = surfaceTones(hex.toRgbOrPaper().band())

/** An action bar on [hex] (SUBMIT, ADD): a deeper shade of the same color. */
fun accentTones(hex: String): SurfaceTones = surfaceTones(hex.toRgbOrPaper().accent())

/**
 * A ribbon in [hex] sitting on a screen in [screenHex]. If the two are too close to tell apart
 * (e.g. a job in its client's own color), the ribbon uses its lighter band instead.
 */
fun ribbonTonesOn(hex: String, screenHex: String): SurfaceTones {
    val ribbon = hex.toRgbOrPaper()
    return if (contrast(ribbon, screenHex.toRgbOrPaper()) < 1.25) bandTones(hex) else surfaceTones(ribbon)
}

fun surfaceTones(background: Rgb): SurfaceTones {
    val text = readableTextOn(background)
    return SurfaceTones(
        background = background,
        text = text,
        titleAlpha = readableAlpha(text, background, Emphasis.Title),
        mutedAlpha = readableAlpha(text, background, Emphasis.Muted),
    )
}

/**
 * The app's own colors (Home, the empty panel), outside any client or job. Paper with ink by
 * day (6am–6pm), ink with paper at night, matching the rule for random pastels.
 */
data class AppTones(
    val isDay: Boolean,
    val background: Rgb,
    val text: Rgb,
    val header: Tone,   // "Recent" / "Clients", softened like the frames but held to 3:1
    val wordmark: Tone, // "Timely"; a logo, so it keeps the frames' softer 73%
    val faint: Tone,    // Idle 00:00:00
    val panel: Rgb,     // The bottom panel when there's no job to show yet
    val panelText: Rgb,
)

fun appTones(isDay: Boolean): AppTones {
    val background = if (isDay) Paper else Ink
    val text = if (isDay) Ink else Paper
    val panel = blend(text, background, 0.07f)
    return AppTones(
        isDay = isDay,
        background = background,
        text = text,
        header = Tone(text, readableAlpha(text, background, Emphasis.Wordmark, minContrast = 3.0)),
        wordmark = Tone(text, Emphasis.Wordmark),
        faint = Tone(text, Emphasis.Faint),
        panel = panel,
        panelText = readableTextOn(panel),
    )
}

/** Digit and unit colors for the timer readout on one background. */
data class ClockTones(val digits: Tone, val units: Tone)

/**
 * Timer readout colors, idle or running. Idle digits are softened like the "On Open" frame,
 * and the small "hr m s" units are faint in both. All are 60pt/22pt bold, so they're held to
 * the 3:1 large-text minimum.
 */
fun clockTones(backgroundHex: String, running: Boolean): ClockTones = clockTones(backgroundHex.toRgbOrPaper(), running)

/** The same, for the part of the readout that sits inside the cyan circle. */
fun clockTonesInCircle(running: Boolean): ClockTones = clockTones(FixedColors.TimerCyan, running)

private fun clockTones(background: Rgb, running: Boolean): ClockTones {
    val text = readableTextOn(background)
    val digitsAlpha = if (running) Emphasis.Full else readableAlpha(text, background, 0.65f, minContrast = 3.0)
    val unitsAlpha = readableAlpha(text, background, 0.3f, minContrast = 3.0)
    return ClockTones(Tone(text, digitsAlpha), Tone(text, unitsAlpha))
}

/**
 * A low-opacity white button on a colored surface (the color wheel's Done): the white's alpha,
 * and the label color. The white wash lightens what's behind it, so the label is picked against
 * the washed color. If no label color would reach 4.5:1, the wash is eased off until one does.
 */
fun whiteWash(surfaceHex: String, preferredAlpha: Float = 0.3f): Pair<Float, Rgb> {
    val surface = surfaceHex.toRgbOrPaper()
    val white = Rgb(255, 255, 255)
    var alpha = preferredAlpha
    while (alpha > 0.05f) {
        val washed = blend(white, surface, alpha)
        if (contrast(readableTextOn(washed), washed) >= MinTextContrast) break
        alpha -= 0.05f
    }
    return alpha to readableTextOn(blend(white, surface, alpha))
}

/** Stored colors are always valid, but a screen still loading falls back to paper. */
fun String.toRgbOrPaper(): Rgb = Rgb.fromHex(this) ?: Paper
