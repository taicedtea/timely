package com.taicedtea.timely.client

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.taicedtea.timely.color.PastelTone
import com.taicedtea.timely.theme.bandColors
import com.taicedtea.timely.ui.NameAndColorSheet
import com.taicedtea.timely.ui.TimelyTextField

@Composable
fun AddJobSheet(
    suggestedColor: String,
    tone: PastelTone,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String, colorHex: String) -> Unit,
) {
    var description by remember { mutableStateOf("") }

    NameAndColorSheet(
        placeholder = "New job",
        suggestedColor = suggestedColor,
        tone = tone,
        onDismiss = onDismiss,
        onAdd = { name, colorHex -> onCreate(name, description, colorHex) },
        extraFields = { sheetHex ->
            TimelyTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = "Description (optional)",
                colors = bandColors(sheetHex),
                singleLine = false,
            )
        },
    )
}
