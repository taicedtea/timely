package com.taicedtea.timely.timer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.taicedtea.timely.theme.TimelyColors
import com.taicedtea.timely.theme.TimelyTheme
import kotlinx.coroutines.launch

/** How long END must be held. Long enough that a stray touch can't end a session. */
private const val HoldMillis = 1000

/** The red END bar from the "On Counting" frame. */
@Composable
fun BoxScope.EndBar(visible: Boolean, onClick: () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
        modifier = Modifier.align(Alignment.BottomCenter),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(TimelyColors.EndRed)
                .clickable(onClick = onClick)
                .navigationBarsPadding()
                .height(EndBarHeight),
        ) {
            Text("END", style = TimelyTheme.type.button, color = TimelyColors.Paper)
        }
    }
}

/** 131pt in the frame, including the home indicator area. */
val EndBarHeight = 97.dp

/**
 * The "Hold to end" sheet ("On Ending" frame). It covers everything below the title. Holding
 * anywhere on it fills it with a darker red from the bottom over one second. Letting go early
 * drains the fill; holding to the top ends the session with a haptic tap. Tapping the strip
 * above the sheet cancels.
 */
@Composable
fun BoxScope.HoldToEndSheet(visible: Boolean, onComplete: () -> Unit, onCancel: () -> Unit) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.matchParentSize()) {
        Column(Modifier.fillMaxSize()) {
            // Tap above the sheet to cancel. It's transparent so the title stays visible, as in the frame.
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(SheetTopFraction)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onCancel),
            )
            Box(Modifier.weight(1f - SheetTopFraction))
        }
    }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
        modifier = Modifier.align(Alignment.BottomCenter).fillMaxHeight(1f - SheetTopFraction),
    ) {
        HoldArea(onComplete)
    }
}

/** The sheet starts at 165pt of the 874pt frame. */
private const val SheetTopFraction = 165f / 874f

@Composable
private fun HoldArea(onComplete: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    Box(
        Modifier
            .fillMaxSize()
            .background(TimelyColors.HoldRed.copy(alpha = 0.94f))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        val fill = scope.launch {
                            val remaining = (HoldMillis * (1f - progress.value)).toInt()
                            progress.animateTo(1f, tween(remaining, easing = LinearEasing))
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onComplete()
                        }
                        tryAwaitRelease()
                        if (progress.value < 1f) {
                            fill.cancel()
                            scope.launch { progress.animateTo(0f, tween(250)) }
                        }
                    },
                )
            },
    ) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(progress.value)
                .background(TimelyColors.Ink.copy(alpha = 0.14f)),
        )
        // Centered on the screen (not the sheet), matching the frame.
        Text(
            "Hold to end",
            style = TimelyTheme.type.hold,
            color = TimelyColors.Paper,
            modifier = Modifier.align(HoldTextAlignment),
        )
    }
}

/** The sheet spans 19%–100% of the screen, so the screen's middle sits a little above the sheet's middle. */
private val HoldTextAlignment = androidx.compose.ui.BiasAlignment(
    horizontalBias = 0f,
    verticalBias = ((0.5f - SheetTopFraction) / (1f - SheetTopFraction)) * 2f - 1f,
)
