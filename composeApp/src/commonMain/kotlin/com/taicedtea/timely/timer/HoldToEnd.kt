package com.taicedtea.timely.timer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.taicedtea.timely.theme.TimelyColors
import com.taicedtea.timely.theme.TimelyTheme
import kotlinx.coroutines.launch

/** How long END must be held for the red to reach the top. Long enough that a stray touch can't end a session. */
private const val HoldMillis = 1200

/** 131pt in the frame, including the home indicator area. */
val EndBarHeight = 97.dp

/**
 * The red END bar ("On Counting" frame). Press and hold it: the label becomes "Hold to End"
 * and the red rises from the bar to the top of the screen. Let go early and it drains back.
 * When it reaches the top there's a haptic tap and [onHoldComplete] shows the notes page.
 */
@Composable
fun BoxScope.EndBar(visible: Boolean, onHoldComplete: () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
        modifier = Modifier.matchParentSize(),
    ) {
        HoldToEnd(onHoldComplete)
    }
}

@Composable
private fun HoldToEnd(onHoldComplete: () -> Unit) {
    val progress = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val barHeight = EndBarHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // The red: the bar itself at rest, rising to the full screen as the hold completes.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(lerp(barHeight, maxHeight, progress.value))
                .background(TimelyColors.EndRed),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(EndBarHeight)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isHolding = true
                            val fill = scope.launch {
                                val remaining = (HoldMillis * (1f - progress.value)).toInt()
                                progress.animateTo(1f, tween(remaining, easing = LinearEasing))
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onHoldComplete()
                            }
                            tryAwaitRelease()
                            isHolding = false
                            if (progress.value < 1f) {
                                fill.cancel()
                                scope.launch { progress.animateTo(0f, tween(250)) }
                            }
                        },
                    )
                },
        ) {
            Text(if (isHolding) "Hold to End" else "END", style = TimelyTheme.type.button, color = TimelyColors.Paper)
        }
    }
}
