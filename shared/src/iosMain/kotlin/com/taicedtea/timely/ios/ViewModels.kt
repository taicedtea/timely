package com.taicedtea.timely.ios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import com.taicedtea.timely.AppViewModel
import com.taicedtea.timely.client.ClientDetailViewModel
import com.taicedtea.timely.history.HistoryViewModel
import com.taicedtea.timely.home.HomeViewModel
import com.taicedtea.timely.session.LiveSessions
import com.taicedtea.timely.timer.TimerViewModel
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/**
 * Builds the shared ViewModels for SwiftUI. Each SwiftUI screen owns one and calls
 * [ViewModelOwner.clear] when it goes away, which stops the ViewModel's coroutines.
 */
object ViewModels : KoinComponent {
    fun app() = ViewModelOwner(AppViewModel(get(), get()))

    fun home() = ViewModelOwner(HomeViewModel(get(), get(), get(), get()))

    fun clientDetail(clientId: Long, startAddingJob: Boolean) =
        ViewModelOwner(ClientDetailViewModel(clientId, startAddingJob, get(), get(), get()))

    fun timer(jobId: Long) = ViewModelOwner(TimerViewModel(jobId, get(), get(), get(), get()))

    /** [clientId] null shows every client. */
    fun history(clientId: Long?) = ViewModelOwner(HistoryViewModel(clientId, get(), get()))
}

/** Shared services Swift uses outside a screen (the Live Activity and widget sync). */
object Services : KoinComponent {
    val liveSessions: LiveSessions get() = get()
}

/** Holds one ViewModel the way an Android screen would, so Swift can clear it when the screen closes. */
class ViewModelOwner<T : ViewModel>(val viewModel: T) {
    private val store = ViewModelStore().apply { put("screen", viewModel) }

    fun clear() = store.clear()
}
