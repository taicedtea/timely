package com.taicedtea.timely.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/** Spacing, measured from the frames. */
object Spacing {
    val homeEdge = 36.dp        // "Recent" / "Clients" headers on Home
    val ribbonText = 32.dp      // Text inside Home ribbons
    val ribbonHeight = 57.dp    // Home ribbons (Recent and Clients)
    val ribbonGap = 14.dp       // Space between ribbons
    val detailEdge = 28.dp      // Client Detail and Timer screens
    val rowGap = 10.dp          // Space between job rows
    val sectionGap = 48.dp
}

private val LocalTimelyType = staticCompositionLocalOf<TimelyType> {
    error("Wrap the UI in TimelyTheme { }")
}

private val LocalAppPalette = compositionLocalOf { appPalette(isDay = true) }

object TimelyTheme {
    val type: TimelyType
        @Composable get() = LocalTimelyType.current

    /** Day or night colors for the app's own screens. */
    val palette: AppPalette
        @Composable get() = LocalAppPalette.current
}

@Composable
fun TimelyTheme(isDay: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalTimelyType provides rememberTimelyType(),
        LocalAppPalette provides remember(isDay) { appPalette(isDay) },
        content = content,
    )
}
