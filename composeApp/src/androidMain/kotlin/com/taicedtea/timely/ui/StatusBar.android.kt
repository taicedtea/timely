package com.taicedtea.timely.ui

import android.view.Window
import androidx.core.view.WindowCompat

/** Set by MainActivity so shared code can style the status bar. */
object AndroidStatusBar {
    var window: Window? = null
}

actual fun applyStatusBarIcons(dark: Boolean) {
    val window = AndroidStatusBar.window ?: return
    WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = dark
}
