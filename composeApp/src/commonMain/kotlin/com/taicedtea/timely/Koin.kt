package com.taicedtea.timely

import com.taicedtea.timely.di.sharedModule
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module

/** Starts dependency injection. Each platform passes in its own pieces (like the database driver). */
fun initKoin(platformModule: Module, config: KoinApplication.() -> Unit = {}) {
    startKoin {
        config()
        modules(platformModule, sharedModule)
    }
}
