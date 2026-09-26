package com.taicedtea.timely.ios

import com.taicedtea.timely.data.DatabaseDriverFactory
import com.taicedtea.timely.di.sharedModule
import org.koin.core.context.startKoin
import org.koin.dsl.module

/** Called once from Swift when the app launches: opens the database and wires up the repositories. */
fun startTimely() {
    startKoin {
        modules(module { single { DatabaseDriverFactory() } }, sharedModule)
    }
}
