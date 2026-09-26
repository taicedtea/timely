package com.taicedtea.timely

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taicedtea.timely.color.PastelTone
import com.taicedtea.timely.color.pastelToneAt
import com.taicedtea.timely.data.TimerRepository
import com.taicedtea.timely.time.ticks
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** App-wide state: day/night, and decisions made at launch. */
class AppViewModel(
    private val timerRepository: TimerRepository,
    clock: Clock,
) : ViewModel() {
    private val timeZone = TimeZone.currentSystemDefault()

    /** Day (6am–6pm) uses the light palette, night the dark one. Re-checked every minute. */
    val isDay: StateFlow<Boolean> = clock.ticks(1.minutes)
        .map { isDayAt(it) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, isDayAt(clock.now()))

    /** If a session was left running (or paused), its job, so the app can reopen its Timer. */
    suspend fun activeJobIdAtLaunch(): Long? = timerRepository.getActiveEntry()?.jobId

    private fun isDayAt(now: Instant) = pastelToneAt(now, timeZone) == PastelTone.Light
}
