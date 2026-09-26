package com.taicedtea.timely.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.taicedtea.timely.color.Rgb
import com.taicedtea.timely.color.band
import com.taicedtea.timely.color.readableAlpha
import com.taicedtea.timely.color.readableTextOn
import com.taicedtea.timely.color.Ink as InkRgb
import com.taicedtea.timely.color.Paper as PaperRgb

/** Every fixed color in the app, sampled from the Figma frames. */
object TimelyColors {
    val AppGreen = Color(0xFF629677)      // Home background, SUBMIT bar
    val PanelGreen = Color(0xFF4C795E)    // Home "resume last job" panel
    val QuickMint = Color(0xFF87C5A0)     // Home "start quick timer" panel
    val EndRed = Color(0xFFE67676)        // Timer END bar and "Hold to end" sheet
    val TimerCyan = Color(0xFFAEECEF)     // Timer circle
    val HoldRed = Color(0xFFE87977)       // "Hold to end" sheet
    val Paper = PaperRgb.toColor()        // Light text, sheet background, calendar card
    val Ink = InkRgb.toColor()            // Dark text
}

/**
 * How strongly text shows on a background. The frames use full ink for body text
 * and lighter ink for big titles and secondary lines.
 */
object Emphasis {
    const val Full = 1f
    const val Icon = 0.82f     // Calendar icon on Home
    const val Title = 0.76f    // Client name title, date line
    const val Wordmark = 0.73f // "Timely" on Home
    const val Muted = 0.67f    // "Jobs" header, descriptions, hours
    const val Faint = 0.33f    // Idle 00:00:00 on the Home panel
}

/**
 * "Recent" / "Clients" and the calendar icon on Home. The ribbons frame softens them to 73%
 * white, which is 2.5:1 on the green; this keeps the softening but lifts it to the 3:1
 * large-text minimum.
 *
 * A getter rather than a stored value: stored, it was read before the colors it depends on were
 * ready on iOS and came out black.
 */
val HomeHeaderColor: Color
    get() = TimelyColors.Paper.copy(
        alpha = readableAlpha(PaperRgb, Rgb(0x62, 0x96, 0x77), Emphasis.Wordmark, minContrast = 3.0),
    )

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
)

/** Colors for a screen filled with [hex] (e.g. Client Detail in the client's color). */
fun surfaceColors(hex: String): SurfaceColors = surfaceColors(hex.toRgb())

/** Colors for the lighter band of [hex] (job rows, text boxes). */
fun bandColors(hex: String): SurfaceColors = surfaceColors(hex.toRgb().band())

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

fun colorFromHex(hex: String): Color = hex.toRgb().toColor()

private fun String.toRgb(): Rgb = Rgb.fromHex(this) ?: Rgb(0x62, 0x96, 0x77)

private fun Rgb.toColor(): Color = Color(r, g, b)
