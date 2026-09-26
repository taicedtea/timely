package com.taicedtea.timely

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// TODO(phase 2): replace with the real Home screen and navigation.
@Composable
fun App() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF63957A)),
        contentAlignment = Alignment.Center,
    ) {
        Text("Timely", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    }
}
