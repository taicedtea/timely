package com.taicedtea.timely

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taicedtea.timely.intro.IntroScreen
import com.taicedtea.timely.navigation.TimelyNavHost
import com.taicedtea.timely.theme.TimelyTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App(appViewModel: AppViewModel = koinViewModel()) {
    val isDay by appViewModel.isDay.collectAsStateWithLifecycle()
    TimelyTheme(isDay = isDay) {
        // The intro plays once per launch, over the app, which loads underneath it
        // (including reopening a running timer). It fades out after the logo has held.
        var showIntro by rememberSaveable { mutableStateOf(true) }
        Box {
            TimelyNavHost(appViewModel)
            AnimatedVisibility(visible = showIntro, exit = fadeOut(tween(500))) {
                IntroScreen(onFinished = { showIntro = false })
            }
        }
    }
}
