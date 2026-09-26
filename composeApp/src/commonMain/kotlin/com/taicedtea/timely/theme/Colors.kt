package com.taicedtea.timely.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.taicedtea.timely.color.ClockTones
import com.taicedtea.timely.color.FixedColors
import com.taicedtea.timely.color.Rgb
import com.taicedtea.timely.color.SurfaceTones
import com.taicedtea.timely.color.Tone
import com.taicedtea.timely.color.accentTones
import com.taicedtea.timely.color.appTones
import com.taicedtea.timely.color.bandTones
import com.taicedtea.timely.color.clockTones
import com.taicedtea.timely.color.clockTonesInCircle
import com.taicedtea.timely.color.ribbonTonesOn
import com.taicedtea.timely.color.surfaceTones
import com.taicedtea.timely.color.toRgbOrPaper
import com.taicedtea.timely.color.whiteWash
import com.taicedtea.timely.color.Ink as InkRgb
import com.taicedtea.timely.color.Paper as PaperRgb

// The color rules live in shared (`color/Tones.kt`) so iOS paints the same colors; this file
// only turns them into Compose Colors.

/** Every fixed color in the app. Everything else comes from the day/night palette or a client/job color. */
object TimelyColors {
    val DeleteText = FixedColors.DeleteText.toColor()
    val EndRed = FixedColors.EndRed.toColor()
    val TimerCyan = FixedColors.TimerCyan.toColor()
    val Paper = PaperRgb.toColor()        // Light text, sheet background, calendar card
    val Ink = InkRgb.toColor()            // Dark text
}

/** The app's own colors (Home, the empty panel), outside any client or job. */
@Immutable
data class AppPalette(
    val isDay: Boolean,
    val background: Color,
    val text: Color,
    val header: Color,
    val wordmark: Color,
    val faint: Color,
    val panel: Color,
    val panelText: Color,
)

fun appPalette(isDay: Boolean): AppPalette {
    val tones = appTones(isDay)
    return AppPalette(
        isDay = isDay,
        background = tones.background.toColor(),
        text = tones.text.toColor(),
        header = tones.header.toColor(),
        wordmark = tones.wordmark.toColor(),
        faint = tones.faint.toColor(),
        panel = tones.panel.toColor(),
        panelText = tones.panelText.toColor(),
    )
}

/** The colors for one surface tinted by a client or job. */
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
fun surfaceColors(hex: String): SurfaceColors = surfaceTones(hex).toColors()

/** Colors for the lighter band of [hex] (job rows, text boxes). */
fun bandColors(hex: String): SurfaceColors = bandTones(hex).toColors()

/** Colors for a ribbon in [hex] on a screen in [screenHex]. */
fun ribbonColorsOn(hex: String, screenHex: String): SurfaceColors = ribbonTonesOn(hex, screenHex).toColors()

/** Colors for an action bar on [hex] (SUBMIT, ADD): a deeper shade of the same color. */
fun accentColors(hex: String): SurfaceColors = accentTones(hex).toColors()

/** Digit and unit colors for the timer readout on one background. */
@Immutable
data class ClockColors(val digits: Color, val units: Color)

fun clockColors(backgroundHex: String, running: Boolean): ClockColors = clockTones(backgroundHex, running).toColors()

/** The same, for the part of the readout that sits inside the cyan circle. */
fun clockColorsInCircle(running: Boolean): ClockColors = clockTonesInCircle(running).toColors()

/** The color wheel's Done: a low-opacity white on the sheet, and a label that reads on it. */
fun whiteWashButton(surfaceHex: String, preferredAlpha: Float = 0.3f): Pair<Color, Color> {
    val (alpha, label) = whiteWash(surfaceHex, preferredAlpha)
    return Color.White.copy(alpha = alpha) to label.toColor()
}

fun colorFromHex(hex: String): Color = hex.toRgbOrPaper().toColor()

private fun SurfaceTones.toColors(): SurfaceColors {
    val textColor = text.toColor()
    return SurfaceColors(
        background = background.toColor(),
        text = textColor,
        title = textColor.copy(alpha = titleAlpha),
        muted = textColor.copy(alpha = mutedAlpha),
    )
}

private fun ClockTones.toColors() = ClockColors(digits.toColor(), units.toColor())

private fun Tone.toColor(): Color = rgb.toColor().copy(alpha = alpha)

private fun Rgb.toColor(): Color = Color(r, g, b)
