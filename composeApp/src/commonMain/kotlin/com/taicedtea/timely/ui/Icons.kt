package com.taicedtea.timely.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Icons are drawn in code to match the frames' simple line style, so no icon library is needed.

/** Rounded calendar with a header line and two rows of day squares. */
@Composable
fun CalendarIcon(color: Color, modifier: Modifier = Modifier, width: Dp = 48.dp) {
    Canvas(modifier.size(width = width, height = width * 5 / 6)) {
        val stroke = 3.dp.toPx()
        val inset = stroke / 2
        drawRoundRect(
            color = color,
            topLeft = Offset(inset, inset),
            size = Size(size.width - stroke, size.height - stroke),
            cornerRadius = CornerRadius(8.dp.toPx()),
            style = Stroke(stroke),
        )
        val headerY = size.height * 0.3f
        drawLine(color, Offset(inset, headerY), Offset(size.width - inset, headerY), stroke)

        val cell = 4.dp.toPx()
        val gap = 2.5.dp.toPx()
        val columns = 6
        val gridWidth = columns * cell + (columns - 1) * gap
        val startX = (size.width - gridWidth) / 2
        listOf(size.height * 0.45f, size.height * 0.65f).forEach { rowY ->
            repeat(columns) { col ->
                drawRect(color, Offset(startX + col * (cell + gap), rowY), Size(cell, cell))
            }
        }
    }
}

/** Thin plus sign used next to section headers. */
@Composable
fun PlusIcon(color: Color, modifier: Modifier = Modifier, iconSize: Dp = 34.dp) {
    Canvas(modifier.size(iconSize)) {
        val stroke = 3.dp.toPx()
        val mid = size.width / 2
        drawLine(color, Offset(mid, 0f), Offset(mid, size.height), stroke)
        drawLine(color, Offset(0f, mid), Offset(size.width, mid), stroke)
    }
}

/** Small clock face shown before the date on Client Detail. */
@Composable
fun ClockIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val stroke = 2.dp.toPx()
        val radius = size.minDimension / 2 - stroke / 2
        drawCircle(color, radius, style = Stroke(stroke))
        drawLine(color, center, Offset(center.x, center.y - radius * 0.6f), stroke, StrokeCap.Round)
    }
}

/** Left-pointing chevron for going back. */
@Composable
fun BackChevron(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 14.dp, height = 24.dp)) {
        val stroke = 3.dp.toPx()
        val inset = stroke / 2
        drawLine(color, Offset(size.width - inset, inset), Offset(inset, size.height / 2), stroke, StrokeCap.Round)
        drawLine(color, Offset(inset, size.height / 2), Offset(size.width - inset, size.height - inset), stroke, StrokeCap.Round)
    }
}

/** Trash can: lid with a handle, and a tapered can. Shown behind a swiped Recent ribbon. */
@Composable
fun TrashIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 30.dp, height = 36.dp)) {
        val stroke = 3.dp.toPx()
        val w = size.width
        val h = size.height
        // Handle and lid
        drawLine(color, Offset(w * 0.35f, stroke / 2), Offset(w * 0.65f, stroke / 2), stroke, StrokeCap.Round)
        drawLine(color, Offset(stroke / 2, h * 0.16f), Offset(w - stroke / 2, h * 0.16f), stroke, StrokeCap.Round)
        // Can
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.12f, h * 0.24f)
            lineTo(w * 0.2f, h - stroke / 2)
            lineTo(w * 0.8f, h - stroke / 2)
            lineTo(w * 0.88f, h * 0.24f)
        }
        drawPath(path, color, style = Stroke(stroke, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}
