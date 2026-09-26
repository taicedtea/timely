package com.taicedtea.timely

import com.taicedtea.timely.client.ClientDetailViewModel
import com.taicedtea.timely.di.sharedModule
import com.taicedtea.timely.home.HomeViewModel
import com.taicedtea.timely.timer.TimerViewModel
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** One ViewModel per screen. Screen arguments (like a client id) are passed in as parameters. */
val appModule = module {
    viewModel { HomeViewModel(get(), get(), get(), get()) }
    viewModel { (clientId: Long, startAddingJob: Boolean) ->
        ClientDetailViewModel(clientId, startAddingJob, get(), get(), get())
    }
    viewModel { (jobId: Long) -> TimerViewModel(jobId, get(), get(), get(), get()) }
    viewModel { AppViewModel(get()) }
}

/** Starts dependency injection. Each platform passes in its own pieces (like the database driver). */
fun initKoin(platformModule: Module, config: KoinApplication.() -> Unit = {}) {
    startKoin {
        config()
        modules(platformModule, sharedModule, appModule)
    }
}
