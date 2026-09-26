package com.taicedtea.timely.home

import androidx.compose.runtime.Composable
import com.taicedtea.timely.color.PastelTone
import com.taicedtea.timely.ui.NameAndColorSheet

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
