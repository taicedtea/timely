package com.lanialab.timely.home

import androidx.compose.runtime.Composable
import com.lanialab.timely.color.PastelTone
import com.lanialab.timely.ui.NameAndColorSheet

@Composable
fun AddClientSheet(
    suggestedColor: String,
    tone: PastelTone,
    onDismiss: () -> Unit,
    onCreate: (name: String, colorHex: String) -> Unit,
) {
    NameAndColorSheet(
        placeholder = "New client",
        suggestedColor = suggestedColor,
        tone = tone,
        onDismiss = onDismiss,
        onAdd = onCreate,
    )
}
