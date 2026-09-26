package com.taicedtea.timely.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.taicedtea.timely.theme.Spacing
import com.taicedtea.timely.theme.TimelyColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** A full-width colored band with its text inset, as in the "Homescreen - ribbons" frames (57pt). */
@Composable
fun Ribbon(color: Color, onClick: (() -> Unit)?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(Spacing.ribbonHeight)
            .background(color)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Spacing.ribbonText),
    ) {
        content()
    }
}

/** The red area revealed behind a swiped row (125pt in the "ribbons swipe" frame). */
private val RevealWidth = 125.dp

/**
 * Swipe a row left to reveal a red trash button; tap it to delete (or remove). A long swipe
 * (past 60% of the width) does it straight away. Tapping a row that's swiped open closes it.
 * The row can be any height; the red area matches it.
 *
 * [onDelete] may show a confirmation instead of deleting: the row slides back if it's still
 * there afterwards.
 */
@Composable
fun SwipeToDelete(
    onDelete: () -> Unit,
    content: @Composable (closeOrElse: (() -> Unit) -> Unit) -> Unit,
) {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val revealPx = with(LocalDensity.current) { RevealWidth.toPx() }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val widthPx = constraints.maxWidth.toFloat()

        fun delete() {
            scope.launch {
                offset.animateTo(-widthPx, tween(200))
                onDelete()
                offset.animateTo(0f, tween(250)) // back in place if the row survives (e.g. delete was cancelled)
            }
        }

        Box(Modifier.matchParentSize().background(TimelyColors.EndRed)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(RevealWidth)
                    .fillMaxHeight()
                    .clickable { delete() },
            ) {
                TrashIcon(TimelyColors.Paper)
            }
        }

        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .pointerInput(widthPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            when {
                                offset.value < -widthPx * 0.6f -> delete()
                                offset.value < -revealPx / 2 -> scope.launch { offset.animateTo(-revealPx) }
                                else -> scope.launch { offset.animateTo(0f) }
                            }
                        },
                    ) { change, dragAmount ->
                        change.consume()
                        scope.launch { offset.snapTo((offset.value + dragAmount).coerceIn(-widthPx, 0f)) }
                    }
                },
        ) {
            content { open -> if (offset.value != 0f) scope.launch { offset.animateTo(0f) } else open() }
        }
    }
}

/** A ribbon you can swipe away. Tapping opens it (unless it's swiped open, which closes it instead). */
@Composable
fun SwipeableRibbon(
    color: Color,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    content: @Composable () -> Unit,
) {
    SwipeToDelete(onDelete = onDelete) { closeOrElse ->
        Ribbon(color = color, onClick = { closeOrElse(onClick) }, content = content)
    }
}
