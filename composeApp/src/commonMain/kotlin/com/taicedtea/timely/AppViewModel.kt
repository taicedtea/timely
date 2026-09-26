package com.taicedtea.timely

import androidx.lifecycle.ViewModel
import com.taicedtea.timely.data.TimerRepository

/** App-wide decisions made at launch. */
class AppViewModel(private val timerRepository: TimerRepository) : ViewModel() {
    /** If a session was left running (or paused), its job, so the app can reopen its Timer. */
    suspend fun activeJobIdAtLaunch(): Long? = timerRepository.getActiveEntry()?.jobId
}
