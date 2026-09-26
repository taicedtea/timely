package com.taicedtea.timely.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.taicedtea.timely.color.Rgb
import com.taicedtea.timely.color.ensureReadable
import com.taicedtea.timely.theme.TimelyColors
import com.taicedtea.timely.theme.TimelyTheme
import com.taicedtea.timely.theme.colorFromHex
import com.taicedtea.timely.theme.whiteWashButton
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// TODO(design): custom color wheel. No frame yet.

/**
 * Pick any color: drag on the wheel for hue (around) and saturation (out from the middle),
 * and on the bar below for brightness. The preview shows the color the client or job will
 * actually get: if the pick would make text hard to read, it's nudged lighter or darker.
 */
@Composable
fun ColorWheelPicker(
    initial: String,
    onChange: (String) -> Unit,
    onDone: (String) -> Unit,
) {
    val start = remember(initial) { colorFromHex(initial).toHsv() }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var saturation by remember { mutableFloatStateOf(start[1]) }
    var brightness by remember { mutableFloatStateOf(start[2].coerceAtLeast(0.2f)) }

    val picked = Color.hsv(hue, saturation, brightness)
    val finalHex = picked.toRgb().ensureReadable().toHex()
    // The sheet follows the wheel live.
    LaunchedEffect(finalHex) { onChange(finalHex) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            HueSaturationWheel(hue, saturation, brightness) { h, s -> hue = h; saturation = s }
            DoneButton(finalHex, onClick = { onDone(finalHex) })
        }
        BrightnessBar(hue, saturation, brightness) { brightness = it }
    }
}

private val WheelSize = 200.dp

@Composable
private fun HueSaturationWheel(hue: Float, saturation: Float, brightness: Float, onChange: (Float, Float) -> Unit) {
    fun pick(position: Offset, size: Float) {
        val center = size / 2
        val dx = position.x - center
        val dy = position.y - center
        val angle = radiansToDegrees(atan2(dy, dx))
        onChange((angle + 360f) % 360f, (hypot(dx, dy) / center).coerceIn(0f, 1f))
    }
    Canvas(
        Modifier
            .size(WheelSize)
            .pointerInput(Unit) { detectTapGestures { pick(it, size.width.toFloat()) } }
            .pointerInput(Unit) { detectDragGestures { change, _ -> pick(change.position, size.width.toFloat()) } },
    ) {
        val radius = size.minDimension / 2
        // Hue around the edge, fading to white in the middle, dimmed by the brightness setting.
        drawCircle(Brush.sweepGradient(RainbowColors, center), radius)
        drawCircle(Brush.radialGradient(listOf(Color.White, Color.White.copy(alpha = 0f)), center, radius), radius)
        drawCircle(Color.Black.copy(alpha = 1f - brightness), radius)

        val angle = degreesToRadians(hue)
        val marker = Offset(center.x + cos(angle) * radius * saturation, center.y + sin(angle) * radius * saturation)
        drawCircle(Color.White, 12.dp.toPx(), marker, style = Stroke(3.dp.toPx()))
        drawCircle(TimelyColors.Ink, 14.dp.toPx(), marker, style = Stroke(1.dp.toPx()))
    }
}

@Composable
private fun BrightnessBar(hue: Float, saturation: Float, brightness: Float, onChange: (Float) -> Unit) {
    fun pick(x: Float, width: Float) = onChange((x / width).coerceIn(0.2f, 1f))
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .pointerInput(Unit) { detectTapGestures { pick(it.x, size.width.toFloat()) } }
            .pointerInput(Unit) { detectDragGestures { change, _ -> pick(change.position.x, size.width.toFloat()) } },
    ) {
        drawRect(Brush.horizontalGradient(listOf(Color.Black, Color.hsv(hue, saturation, 1f))))
        val x = size.width * brightness
        drawCircle(Color.White, size.height / 2 - 2.dp.toPx(), Offset(x, size.height / 2), style = Stroke(3.dp.toPx()))
    }
}

/** A soft, see-through white circle. The sheet behind it (in [sheetHex]) already previews the color. */
@Composable
private fun DoneButton(sheetHex: String, onClick: () -> Unit) {
    val (wash, textColor) = whiteWashButton(sheetHex)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .background(wash)
            .pointerInput(Unit) { detectTapGestures { onClick() } },
    ) {
        Text("Done", style = TimelyTheme.type.body, color = textColor)
    }
}

private fun Color.toRgb() = Rgb.fromHex("#" + (toArgb() and 0xFFFFFF).toString(16).padStart(6, '0'))!!

/** [hue 0–360, saturation 0–1, brightness 0–1] */
private fun Color.toHsv(): FloatArray {
    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    val d = max - min
    val h = when {
        d == 0f -> 0f
        max == red -> 60f * (((green - blue) / d).mod(6f))
        max == green -> 60f * ((blue - red) / d + 2f)
        else -> 60f * ((red - green) / d + 4f)
    }
    val s = if (max == 0f) 0f else d / max
    return floatArrayOf(h, s, max)
}

private fun radiansToDegrees(radians: Float) = radians * 180f / kotlin.math.PI.toFloat()
private fun degreesToRadians(degrees: Float) = degrees * kotlin.math.PI.toFloat() / 180f
