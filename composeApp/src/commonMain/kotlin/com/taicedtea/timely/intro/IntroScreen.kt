package com.taicedtea.timely.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.taicedtea.timely.theme.TimelyColors
import com.taicedtea.timely.theme.TimelyTheme
import com.taicedtea.timely.ui.StatusBarIcons
import kotlinx.coroutines.delay

/** 300pt in the 402pt-wide "Intro" frames, centered on the screen. */
private val IntroCircle = 300.dp

/**
 * The launch intro ("Intro 1–4" frames, played from 4 back to 1): a clock hand sweeps around
 * from 3 o'clock and reveals the "Timely" circle, the logo holds for two seconds, then
 * [onFinished] lets the whole screen fade away to the app, which has been loading underneath.
 */
@Composable
fun IntroScreen(onFinished: () -> Unit) {
    val hidden = remember { Animatable(1f) } // 1 = nothing shown yet, 0 = full circle

    LaunchedEffect(Unit) {
        hidden.animateTo(0f, tween(durationMillis = 1000, easing = FastOutSlowInEasing))
        delay(2000)
        onFinished()
    }

    // Always paper with an ink circle, day or night, so it continues the native launch screen
    // without a flash; it fades into the day or night palette when it's done.
    StatusBarIcons(dark = true)
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().background(TimelyColors.Paper)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(IntroCircle)
                .clipToRemainingSector(hidden.value)
                .background(TimelyColors.Ink, CircleShape),
        ) {
            Text("Timely", style = TimelyTheme.type.homeHeader, color = TimelyColors.Paper)
        }
    }
}

/**
 * Shows only the part of the circle outside the swept-away sector. Angles start at 3 o'clock and
 * run clockwise, so at [wiped] = 0.25 the quarter from 3 to 6 o'clock is hidden. Animating from 1
 * to 0 reveals the circle, with the visible sector growing counter-clockwise from 3 o'clock.
 */
private fun Modifier.clipToRemainingSector(wiped: Float) = drawWithContent {
    if (wiped <= 0f) {
        drawContent()
        return@drawWithContent
    }
    if (wiped >= 1f) return@drawWithContent
    val remaining = Path().apply {
        moveTo(center.x, center.y)
        arcTo(Rect(0f, 0f, size.width, size.height), startAngleDegrees = 360f * wiped, sweepAngleDegrees = 360f * (1f - wiped), forceMoveTo = false)
        close()
    }
    clipPath(remaining) { this@drawWithContent.drawContent() }
}
