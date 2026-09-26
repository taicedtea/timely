package com.taicedtea.timely.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.taicedtea.timely.theme.TimelyTheme

/**
 * An "02:23:46" readout. Digits use Geist Mono so they don't shift as they tick;
 * colons use regular Geist so they stay narrow, like the frames.
 */
@Composable
fun ClockText(text: String, color: Color, modifier: Modifier = Modifier) {
    val type = TimelyTheme.type
    val colonStyle = SpanStyle(fontFamily = type.body.fontFamily)
    val styled = remember(text, type) {
        buildAnnotatedString {
            text.forEach { char ->
                if (char == ':') withStyle(colonStyle) { append(char) } else append(char)
            }
        }
    }
    Text(styled, style = type.clock, color = color, modifier = modifier)
}
