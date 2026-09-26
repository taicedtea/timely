package com.lanialab.timely

import com.lanialab.timely.client.ClientDetailViewModel
import com.lanialab.timely.di.sharedModule
import com.lanialab.timely.history.HistoryViewModel
import com.lanialab.timely.home.HomeViewModel
import com.lanialab.timely.timer.TimerViewModel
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
    viewModel { AppViewModel(get(), get()) }
    // clientId -1 means every client (Koin parameters can't carry null reliably).
    viewModel { (clientId: Long) -> HistoryViewModel(clientId.takeIf { it >= 0 }, get(), get()) }
}

/** Starts dependency injection. Each platform passes in its own pieces (like the database driver). */
fun initKoin(platformModule: Module, config: KoinApplication.() -> Unit = {}) {
    startKoin {
        config()
        modules(platformModule, sharedModule, appModule)
    }
}
