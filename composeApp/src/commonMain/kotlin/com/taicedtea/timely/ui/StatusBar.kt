package com.taicedtea.timely.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/**
 * Declares whether this screen needs dark status bar icons (time, battery) because it's light,
 * or light icons because it's dark. The top-most screen wins: when it leaves (e.g. the intro
 * fading out, or navigating back), the screen underneath takes over again.
 */
@Composable
fun StatusBarIcons(dark: Boolean) {
    DisposableEffect(dark) {
        val token = StatusBarStack.push(dark)
        onDispose { StatusBarStack.remove(token) }
    }
}

private object StatusBarStack {
    private val entries = mutableListOf<Pair<Any, Boolean>>()

    fun push(dark: Boolean): Any {
        val token = Any()
        entries += token to dark
        applyStatusBarIcons(dark)
        return token
    }

    fun remove(token: Any) {
        entries.removeAll { it.first === token }
        entries.lastOrNull()?.let { applyStatusBarIcons(it.second) }
    }
}

/** Each platform sets its own status bar style. */
expect fun applyStatusBarIcons(dark: Boolean)
