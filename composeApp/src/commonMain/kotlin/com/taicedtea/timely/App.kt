package com.taicedtea.timely

import androidx.compose.runtime.Composable
import com.taicedtea.timely.navigation.TimelyNavHost
import com.taicedtea.timely.theme.TimelyTheme

@Composable
fun App() {
    TimelyTheme {
        TimelyNavHost()
    }
}
