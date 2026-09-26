package com.taicedtea.timely.client

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.taicedtea.timely.color.PastelTone
import com.taicedtea.timely.color.randomPastel
import com.taicedtea.timely.theme.TimelyColors
import com.taicedtea.timely.theme.bandColors
import com.taicedtea.timely.ui.BarButton
import com.taicedtea.timely.ui.ColorPicker
import com.taicedtea.timely.ui.EditableSheetTitle
import com.taicedtea.timely.ui.TimelySheet
import com.taicedtea.timely.ui.TimelyTextField

// TODO(design): Add Job sheet. No frame yet.
@Composable
fun AddJobSheet(
    suggestedColor: String,
    tone: PastelTone,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String, colorHex: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var suggested by remember { mutableStateOf(suggestedColor) }
    var colorHex by remember { mutableStateOf(suggestedColor) }
    val fieldColors = bandColors(colorHex)

    TimelySheet(onDismiss = onDismiss) {
        EditableSheetTitle(value = name, onValueChange = { name = it }, placeholder = "New job")
        TimelyTextField(
            value = description,
            onValueChange = { description = it },
            placeholder = "Description (optional)",
            colors = fieldColors,
            singleLine = false,
        )
        ColorPicker(
            selected = colorHex,
            suggested = suggested,
            onSelect = { colorHex = it },
            onShuffle = {
                // First tap picks the random color; after that each tap rolls a new one.
                if (colorHex == suggested) suggested = randomPastel(tone)
                colorHex = suggested
            },
        )
        BarButton(
            label = "ADD",
            color = TimelyColors.AppGreen,
            enabled = name.isNotBlank(),
            onClick = { onCreate(name, description, colorHex) },
        )
    }
}
