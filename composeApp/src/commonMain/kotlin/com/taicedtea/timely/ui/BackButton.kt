package com.taicedtea.timely.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// TODO(design): the frames have no back control. A plain chevron with a 48pt touch target
// until one is designed. iOS edge-swipe and Android system back also work.
@Composable
fun BackButton(color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick),
    ) {
        BackChevron(color)
    }
}
