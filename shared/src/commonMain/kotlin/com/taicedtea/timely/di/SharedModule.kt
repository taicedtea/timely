package com.taicedtea.timely.di

import com.taicedtea.timely.data.ClientRepository
import com.taicedtea.timely.data.JobRepository
import com.taicedtea.timely.data.TimerRepository
import com.taicedtea.timely.data.createDatabase
import com.taicedtea.timely.session.LiveSessions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * Everything the UI layer needs from `shared`. Each platform also supplies a
 * `DatabaseDriverFactory` (Android needs a Context to build one).
 */
val sharedModule: Module = module {
    single { createDatabase(get()) }
    single<Clock> { Clock.System }
    single { ClientRepository(get(), get(), Dispatchers.IO) }
    single { JobRepository(get(), get(), Dispatchers.IO) }
    single { TimerRepository(get(), get(), Dispatchers.IO) }
    single { LiveSessions(get(), get(), get(), get()) }
}
