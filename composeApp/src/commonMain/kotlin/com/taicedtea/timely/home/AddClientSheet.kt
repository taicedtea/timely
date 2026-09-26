package com.taicedtea.timely.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.taicedtea.timely.color.PastelTone
import com.taicedtea.timely.color.randomPastel
import com.taicedtea.timely.theme.TimelyColors
import com.taicedtea.timely.ui.BarButton
import com.taicedtea.timely.ui.ColorPicker
import com.taicedtea.timely.ui.EditableSheetTitle
import com.taicedtea.timely.ui.TimelySheet

// TODO(design): Add Client sheet. No frame yet.
@Composable
fun AddClientSheet(
    suggestedColor: String,
    tone: PastelTone,
    onDismiss: () -> Unit,
    onCreate: (name: String, colorHex: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var suggested by remember { mutableStateOf(suggestedColor) }
    var colorHex by remember { mutableStateOf(suggestedColor) }

    TimelySheet(onDismiss = onDismiss) {
        EditableSheetTitle(value = name, onValueChange = { name = it }, placeholder = "New client")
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
            onClick = { onCreate(name, colorHex) },
        )
    }
}
