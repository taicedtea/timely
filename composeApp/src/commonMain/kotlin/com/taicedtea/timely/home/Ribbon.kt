package com.taicedtea.timely.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.taicedtea.timely.theme.Spacing
import com.taicedtea.timely.theme.TimelyColors
import com.taicedtea.timely.theme.colorFromHex
import com.taicedtea.timely.ui.TrashIcon
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** A full-width colored band with its text inset, as in the "Homescreen - ribbons" frame. */
@Composable
fun Ribbon(colorHex: String, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(Spacing.ribbonHeight)
            .background(colorFromHex(colorHex))
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.ribbonText),
    ) {
        content()
    }
}

/** The red area revealed behind a swiped ribbon (125pt in the "ribbons swipe" frame). */
private val RevealWidth = 125.dp

/**
 * A ribbon you can swipe left to reveal a trash button; tap the trash to remove. A long swipe
 * (past 60% of the width) removes it straight away. Tapping a ribbon that's swiped open closes
 * it instead of opening it.
 */
@Composable
fun SwipeableRibbon(
    colorHex: String,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    content: @Composable () -> Unit,
) {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val revealPx = with(LocalDensity.current) { RevealWidth.toPx() }

    BoxWithConstraints(Modifier.fillMaxWidth().height(Spacing.ribbonHeight)) {
        val widthPx = constraints.maxWidth.toFloat()

        fun remove() {
            scope.launch {
                offset.animateTo(-widthPx, tween(200))
                onRemove()
            }
        }

        // Behind the ribbon: red, with the trash at the right edge.
        Box(Modifier.fillMaxSize().background(TimelyColors.EndRed)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(RevealWidth)
                    .fillMaxHeight()
                    .clickable { remove() },
            ) {
                TrashIcon(TimelyColors.Paper)
            }
        }

        Ribbon(
            colorHex = colorHex,
            onClick = {
                if (offset.value != 0f) scope.launch { offset.animateTo(0f) } else onClick()
            },
            modifier = Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .pointerInput(widthPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            when {
                                offset.value < -widthPx * 0.6f -> remove()
                                offset.value < -revealPx / 2 -> scope.launch { offset.animateTo(-revealPx) }
                                else -> scope.launch { offset.animateTo(0f) }
                            }
                        },
                    ) { change, dragAmount ->
                        change.consume()
                        scope.launch { offset.snapTo((offset.value + dragAmount).coerceIn(-widthPx, 0f)) }
                    }
                },
            content = content,
        )
    }
}
