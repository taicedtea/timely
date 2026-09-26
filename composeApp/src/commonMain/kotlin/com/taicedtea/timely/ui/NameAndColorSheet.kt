package com.taicedtea.timely.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.taicedtea.timely.theme.TimelyTheme
import com.taicedtea.timely.color.PastelTone
import com.taicedtea.timely.color.randomPastel
import com.taicedtea.timely.theme.SurfaceColors
import com.taicedtea.timely.theme.accentColors
import com.taicedtea.timely.theme.surfaceColors

// TODO(design): the Add Client / Add Job sheet. No frame yet.

/**
 * A sheet for naming something and picking its color:
 * - The whole sheet takes on the chosen color, live while dragging on the color wheel, and
 *   its text, handle and rings switch between dark and light to stay readable.
 * - The title is the name field ("New client" until you type).
 * - While the keyboard is up, the color picker tucks away so the name and ADD sit right
 *   above the keyboard; it comes back when the keyboard closes.
 * - [extraFields] adds anything between the title and the picker (e.g. a job's description).
 */
@Composable
fun NameAndColorSheet(
    placeholder: String,
    suggestedColor: String,
    tone: PastelTone,
    onDismiss: () -> Unit,
    onAdd: (name: String, colorHex: String) -> Unit,
    initialName: String = "",
    initialColor: String = suggestedColor,
    actionLabel: String = "ADD",
    /** When editing, a "Delete …" link above the action bar. */
    deleteLabel: String? = null,
    onDelete: () -> Unit = {},
    extraFields: @Composable (sheetColorHex: String) -> Unit = {},
) {
    var name by remember { mutableStateOf(initialName) }
    var suggested by remember { mutableStateOf(suggestedColor) }
    var colorHex by remember { mutableStateOf(initialColor) }
    /** The wheel's color while it's being dragged, before Done. */
    var previewHex by remember { mutableStateOf<String?>(null) }

    val sheetHex = previewHex ?: colorHex
    val colors = surfaceColors(sheetHex).animated()
    val isKeyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    TimelySheet(onDismiss = onDismiss, colors = colors) {
        EditableSheetTitle(value = name, onValueChange = { name = it }, placeholder = placeholder, colors = colors)
        extraFields(sheetHex)
        AnimatedVisibility(visible = !isKeyboardOpen, enter = expandVertically(), exit = shrinkVertically()) {
            ColorPicker(
                selected = colorHex,
                suggested = suggested,
                ringColor = colors.text,
                onSelect = { colorHex = it },
                onPreview = { previewHex = it },
                onShuffle = {
                    // First tap picks the random color; after that each tap rolls a new one.
                    if (colorHex == suggested) suggested = randomPastel(tone)
                    colorHex = suggested
                },
            )
        }
        if (deleteLabel != null && !isKeyboardOpen) {
            Text(
                deleteLabel,
                style = TimelyTheme.type.body,
                color = colors.text,
                modifier = Modifier.padding(horizontal = 28.dp).clickable(onClick = onDelete).padding(vertical = 8.dp),
            )
        }
        BarButton(
            label = actionLabel,
            colors = accentColors(sheetHex),
            enabled = name.isNotBlank(),
            onClick = { onAdd(name, colorHex) },
        )
    }
}

/** Eases the sheet between colors when a swatch is tapped, instead of snapping. */
@Composable
private fun SurfaceColors.animated(): SurfaceColors {
    val spec = tween<androidx.compose.ui.graphics.Color>(180)
    return SurfaceColors(
        background = animateColorAsState(background, spec).value,
        text = animateColorAsState(text, spec).value,
        title = animateColorAsState(title, spec).value,
        muted = animateColorAsState(muted, spec).value,
    )
}
