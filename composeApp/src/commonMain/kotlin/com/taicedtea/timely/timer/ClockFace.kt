package com.taicedtea.timely.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.taicedtea.timely.theme.ClockColors
import com.taicedtea.timely.theme.TimelyColors
import com.taicedtea.timely.theme.TimelyTheme

/** Circle sizes from the frames: 150pt idle ("On Open"), full width less 31pt a side running ("On Counting"). */
val IdleCircle = 150.dp
private val RunningCircleMargin = 31.dp

fun runningCircle(screenWidth: Dp): Dp = screenWidth - RunningCircleMargin * 2

/**
 * The cyan circle with the time in the middle. [progress] runs 0 (idle: small circle, soft
 * digits) to 1 (running: full circle, solid digits), so one animated value drives both.
 *
 * When the circle is small, the digits hang past its edge. The readout is drawn twice, clipped
 * inside and outside the circle, so each part uses the color that reads on what's behind it.
 */
@Composable
fun ClockFace(
    time: String,
    progress: Float,
    fullDiameter: Dp,
    outside: Pair<ClockColors, ClockColors>, // idle to running, on the screen color
    inside: Pair<ClockColors, ClockColors>,  // idle to running, on the cyan circle
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val diameter = lerp(IdleCircle, fullDiameter, progress)
    val outsideColors = outside.blend(progress)
    val insideColors = inside.blend(progress)

    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Box(Modifier.size(diameter).clip(CircleShape).background(TimelyColors.TimerCyan))
        ClockWithUnits(time, outsideColors, Modifier.clipToCircle(diameter, keepInside = false))
        ClockWithUnits(time, insideColors, Modifier.clipToCircle(diameter, keepInside = true))
        // Generous tap target: the whole readout even when the circle is small.
        Box(
            Modifier
                .size(maxOf(diameter, 260.dp))
                .clip(CircleShape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onTap),
        )
    }
}

private fun Pair<ClockColors, ClockColors>.blend(progress: Float) = ClockColors(
    digits = lerp(first.digits, second.digits, progress),
    units = lerp(first.units, second.units, progress),
)

/** Draws only the part of the content inside (or outside) a centered circle. */
private fun Modifier.clipToCircle(diameter: Dp, keepInside: Boolean) = drawWithContent {
    val radius = diameter.toPx() / 2
    val circle = Path().apply { addOval(Rect(center, radius)) }
    clipPath(circle, if (keepInside) ClipOp.Intersect else ClipOp.Difference) {
        this@drawWithContent.drawContent()
    }
}

/** "02:23:46" with "hr / m / s" centered under each pair of digits, as in the frames. */
@Composable
fun ClockWithUnits(time: String, colors: ClockColors, modifier: Modifier = Modifier) {
    val type = TimelyTheme.type
    val parts = time.split(":")
    val units = listOf("hr", "m", "s")
    Row(verticalAlignment = Alignment.Top, modifier = modifier) {
        parts.forEachIndexed { index, digits ->
            if (index > 0) {
                Text(":", style = type.clock.copy(fontFamily = type.body.fontFamily), color = colors.digits)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(digits, style = type.clock, color = colors.digits)
                // Tucked up under the digits, as in the frame.
                Text(units.getOrElse(index) { "" }, style = type.clockUnit, color = colors.units, modifier = Modifier.offset(y = (-6).dp))
            }
        }
    }
}
