package com.taicedtea.timely.ui

/**
 * Swift (ContentView) listens here and switches the status bar between dark and light icons.
 * [onChange] receives true for dark icons.
 */
object StatusBarBridge {
    var onChange: ((Boolean) -> Unit)? = null
    var darkIcons: Boolean = true
        private set

    internal fun update(dark: Boolean) {
        darkIcons = dark
        onChange?.invoke(dark)
    }
}

actual fun applyStatusBarIcons(dark: Boolean) = StatusBarBridge.update(dark)
