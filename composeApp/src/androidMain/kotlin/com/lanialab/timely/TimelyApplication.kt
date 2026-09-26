package com.lanialab.timely

import android.app.Application
import com.lanialab.timely.data.DatabaseDriverFactory
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

class TimelyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(module { single { DatabaseDriverFactory(get()) } }) {
            androidContext(this@TimelyApplication)
        }
    }
}
