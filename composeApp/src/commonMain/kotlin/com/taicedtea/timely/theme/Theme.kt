package com.taicedtea.timely.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/** Spacing, measured from the frames. */
object Spacing {
    val homeEdge = 36.dp        // "Recent" / "Clients" headers on Home
    val listIndent = 40.dp      // Home list items sit this far right of the header
    val detailEdge = 28.dp      // Client Detail and Timer screens
    val rowGap = 10.dp          // Space between job rows
    val sectionGap = 48.dp
}

private val LocalTimelyType = staticCompositionLocalOf<TimelyType> {
    error("Wrap the UI in TimelyTheme { }")
}

object TimelyTheme {
    val type: TimelyType
        @Composable get() = LocalTimelyType.current
}

@Composable
fun TimelyTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTimelyType provides rememberTimelyType(), content = content)
}
