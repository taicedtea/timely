package com.taicedtea.timely.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.taicedtea.timely.color.Rgb
import com.taicedtea.timely.color.MinTextContrast
import com.taicedtea.timely.color.accent
import com.taicedtea.timely.color.band
import com.taicedtea.timely.color.blend
import com.taicedtea.timely.color.contrast
import com.taicedtea.timely.color.readableAlpha
import com.taicedtea.timely.color.readableTextOn
import com.taicedtea.timely.color.Ink as InkRgb
import com.taicedtea.timely.color.Paper as PaperRgb

/** Every fixed color in the app. Everything else comes from the day/night palette or a client/job color. */
object TimelyColors {
    val DeleteText = Color(0xFFA8322D)    // "Delete" text on paper (the END red is too light for text: 2.9:1)
    val EndRed = Color(0xFFE67676)        // Timer END bar and "Hold to end" sheet
    val TimerCyan = Color(0xFFAEECEF)     // Timer circle
    val Paper = PaperRgb.toColor()        // Light text, sheet background, calendar card
    val Ink = InkRgb.toColor()            // Dark text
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

/**
 * The app's own colors (Home, the empty panel), outside any client or job. Paper with ink by
 * day (6am–6pm), ink with paper at night, matching the rule for random pastels.
 */
@Immutable
data class AppPalette(
    val isDay: Boolean,
    val background: Color,
    val text: Color,
    val header: Color,   // "Recent" / "Clients", softened like the frames but held to 3:1
    val wordmark: Color, // "Timely"; a logo, so it keeps the frames' softer 73%
    val faint: Color,    // Idle 00:00:00
    val panel: Color,    // The bottom panel when there's no job to show yet
    val panelText: Color,
)

fun appPalette(isDay: Boolean): AppPalette {
    val background = if (isDay) PaperRgb else InkRgb
    val text = if (isDay) InkRgb else PaperRgb
    val panel = blend(text, background, 0.07f)
    return AppPalette(
        isDay = isDay,
        background = background.toColor(),
        text = text.toColor(),
        header = text.toColor().copy(alpha = readableAlpha(text, background, Emphasis.Wordmark, minContrast = 3.0)),
        wordmark = text.toColor().copy(alpha = Emphasis.Wordmark),
        faint = text.toColor().copy(alpha = Emphasis.Faint),
        panel = panel.toColor(),
        panelText = readableTextOn(panel).toColor(),
    )
}

/**
 * The colors for one surface tinted by a client or job. Text colors are worked out
 * from the background, so any color the user picks stays readable (4.5:1 or better).
 */
@Immutable
data class SurfaceColors(
    val background: Color,
    val text: Color,   // Primary text and icons
    val title: Color,  // Large titles, softened like the frames
    val muted: Color,  // Secondary text, softened like the frames
) {
    /** Dark text means a light surface, which wants dark status bar icons. */
    val isLight: Boolean get() = text == TimelyColors.Ink
}

/** Colors for a screen filled with [hex] (e.g. Client Detail in the client's color). */
fun surfaceColors(hex: String): SurfaceColors = surfaceColors(hex.toRgb())

/** Colors for the lighter band of [hex] (job rows, text boxes). */
fun bandColors(hex: String): SurfaceColors = surfaceColors(hex.toRgb().band())

/**
 * Colors for a ribbon in [hex] sitting on a screen in [screenHex]. If the two are too close to
 * tell apart (e.g. a job in its client's own color), the ribbon uses its lighter band instead.
 */
fun ribbonColorsOn(hex: String, screenHex: String): SurfaceColors {
    val ribbon = hex.toRgb()
    return if (contrast(ribbon, screenHex.toRgb()) < 1.25) bandColors(hex) else surfaceColors(ribbon)
}

/** Colors for an action bar on [hex] (SUBMIT, ADD): a deeper shade of the same color. */
fun accentColors(hex: String): SurfaceColors = surfaceColors(hex.toRgb().accent())

private fun surfaceColors(background: Rgb): SurfaceColors {
    val text = readableTextOn(background)
    val textColor = text.toColor()
    return SurfaceColors(
        background = background.toColor(),
        text = textColor,
        title = textColor.copy(alpha = readableAlpha(text, background, Emphasis.Title)),
        muted = textColor.copy(alpha = readableAlpha(text, background, Emphasis.Muted)),
    )
}

/** Digit and unit colors for the timer readout on one background. */
@Immutable
data class ClockColors(val digits: Color, val units: Color)

/**
 * Timer readout colors, idle or running. Idle digits are softened like the "On Open" frame,
 * and the small "hr m s" units are faint in both. All are 60pt/22pt bold, so they're held to
 * the 3:1 large-text minimum.
 */
fun clockColors(backgroundHex: String, running: Boolean): ClockColors = clockColors(backgroundHex.toRgb(), running)

/** The same, for the part of the readout that sits inside the cyan circle. */
fun clockColorsInCircle(running: Boolean): ClockColors = clockColors(TimerCyanRgb, running)

private fun clockColors(background: Rgb, running: Boolean): ClockColors {
    val text = readableTextOn(background)
    val digitsAlpha = if (running) Emphasis.Full else readableAlpha(text, background, 0.65f, minContrast = 3.0)
    val unitsAlpha = readableAlpha(text, background, 0.3f, minContrast = 3.0)
    return ClockColors(text.toColor().copy(alpha = digitsAlpha), text.toColor().copy(alpha = unitsAlpha))
}

private val TimerCyanRgb = Rgb(0xAE, 0xEC, 0xEF)

/**
 * A low-opacity white button on a colored surface (the color wheel's Done). The white wash
 * lightens what's behind it, so the label is picked against the washed color. If no label
 * color would reach 4.5:1, the wash is eased off until one does.
 */
fun whiteWashButton(surfaceHex: String, preferredAlpha: Float = 0.3f): Pair<Color, Color> {
    val surface = surfaceHex.toRgb()
    val white = Rgb(255, 255, 255)
    var alpha = preferredAlpha
    while (alpha > 0.05f) {
        val washed = blend(white, surface, alpha)
        if (contrast(readableTextOn(washed), washed) >= MinTextContrast) break
        alpha -= 0.05f
    }
    val washed = blend(white, surface, alpha)
    return Color.White.copy(alpha = alpha) to readableTextOn(washed).toColor()
}

fun colorFromHex(hex: String): Color = hex.toRgb().toColor()

private fun String.toRgb(): Rgb = Rgb.fromHex(this) ?: PaperRgb

private fun Rgb.toColor(): Color = Color(r, g, b)
