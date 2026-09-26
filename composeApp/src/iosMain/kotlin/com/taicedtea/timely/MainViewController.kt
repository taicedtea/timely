package com.taicedtea.timely

import androidx.compose.ui.window.ComposeUIViewController
import com.taicedtea.timely.data.DatabaseDriverFactory
import org.koin.dsl.module

/** Called once from Swift when the app launches. */
fun initialize() {
    initKoin(module { single { DatabaseDriverFactory() } })
}

fun MainViewController() = ComposeUIViewController { App() }
