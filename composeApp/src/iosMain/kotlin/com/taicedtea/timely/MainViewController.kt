package com.taicedtea.timely

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeUIViewController
import com.taicedtea.timely.data.DatabaseDriverFactory
import org.koin.dsl.module

/** Called once from Swift when the app launches. */
fun initialize() {
    initKoin(module { single { DatabaseDriverFactory() } })
}

/** The Compose UI inside a UIKit view controller. Edge-swipe from the left goes back, like native iOS. */
@OptIn(ExperimentalComposeUiApi::class)
fun MainViewController() = ComposeUIViewController(configure = { enableBackGesture = true }) { App() }
