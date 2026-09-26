package com.taicedtea.timely.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.taicedtea.timely.color.DarkPastels
import com.taicedtea.timely.color.LightPastels
import com.taicedtea.timely.theme.TimelyTheme
import com.taicedtea.timely.theme.colorFromHex
import com.taicedtea.timely.theme.surfaceColors

// TODO(design): color picker for the Add Client / Add Job sheets. No frame yet.

/**
 * Two rows of swatches:
 * - a "Shuffle" pill filled with a random pastel (pre-selected, so skipping the choice still
 *   gives a color; tapping it rolls a new one), then 6 light presets
 * - 7 dark presets, then a rainbow circle that opens a color wheel for any color
 */
@Composable
fun ColorPicker(
    selected: String,
    suggested: String,
    ringColor: Color,
    onSelect: (String) -> Unit,
    onPreview: (String?) -> Unit,
    onShuffle: () -> Unit,
) {
    var isWheelOpen by remember { mutableStateOf(false) }
    val isCustom = selected != suggested && selected !in LightPastels && selected !in DarkPastels

    AnimatedContent(targetState = isWheelOpen) { wheelOpen ->
        if (wheelOpen) {
            ColorWheelPicker(
                initial = selected,
                onChange = onPreview,
                onDone = { hex ->
                    onSelect(hex)
                    onPreview(null)
                    isWheelOpen = false
                },
            )
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    ShufflePill(suggested, isSelected = selected == suggested, ringColor = ringColor, onClick = onShuffle)
                    LightPastels.take(6).forEach { hex -> Swatch(hex, selected == hex, ringColor) { onSelect(hex) } }
                }
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    DarkPastels.take(7).forEach { hex -> Swatch(hex, selected == hex, ringColor) { onSelect(hex) } }
                    RainbowSwatch(customHex = selected.takeIf { isCustom }, onClick = { isWheelOpen = true })
                }
            }
        }
    }
}

private val SwatchSize = 36.dp

/** The random color, labeled "Shuffle". Tapping selects it, or rolls a new one if it's already selected. */
@Composable
private fun ShufflePill(hex: String, isSelected: Boolean, ringColor: Color, onClick: () -> Unit) {
    val colors = surfaceColors(hex)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(SwatchSize)
            .width(SwatchSize * 2 + 6.dp)
            .clickable(onClick = onClick)
            .selectionRing(isSelected, ringColor, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(colors.background),
    ) {
        Text("Shuffle", style = TimelyTheme.type.body, color = colors.text)
    }
}

/**
 * Selected swatches get a ring with a gap. The ring is the sheet's readable text color, so it
 * shows against the sheet whatever color the sheet has become.
 */
private fun Modifier.selectionRing(isSelected: Boolean, color: Color, shape: androidx.compose.ui.graphics.Shape) =
    if (isSelected) border(2.dp, color, shape).padding(4.dp) else this

@Composable
private fun Swatch(hex: String, isSelected: Boolean, ringColor: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(SwatchSize)
            .clickable(onClick = onClick)
            .selectionRing(isSelected, ringColor, CircleShape)
            .clip(CircleShape)
            .background(colorFromHex(hex)),
    )
}

/** Opens the color wheel. Once a custom color is chosen, it shows as a dot in the middle of the rainbow. */
@Composable
private fun RainbowSwatch(customHex: String?, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(SwatchSize)
            .clip(CircleShape)
            .background(Brush.sweepGradient(RainbowColors))
            .clickable(onClick = onClick),
    ) {
        if (customHex != null) {
            Box(
                Modifier
                    .size(SwatchSize / 2)
                    .clip(CircleShape)
                    .background(colorFromHex(customHex))
                    .border(2.dp, Color.White, CircleShape),
            )
        }
    }
}

val RainbowColors = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
