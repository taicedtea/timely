package com.taicedtea.timely.time

import com.taicedtea.timely.model.TimeEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Emits the current time right away, then again each time the wall clock crosses a
 * multiple of [period]. For example, a one-minute ticker fires at :00 of every minute,
 * so a displayed clock flips at the same moment the phone's clock does.
 */
fun Clock.ticks(period: Duration): Flow<Instant> = flow {
    val periodMs = period.inWholeMilliseconds
    while (true) {
        val now = now()
        emit(now)
        delay(periodMs - now.toEpochMilliseconds() % periodMs)
    }
}

/**
 * Time worked in [entry], re-emitted each time it crosses a whole second, so the readout
 * flips exactly on the second. A paused or finished entry doesn't change, so it emits once.
 */
fun Clock.workedTicks(entry: TimeEntry): Flow<Duration> = flow {
    while (true) {
        val worked = entry.duration(now())
        emit(worked)
        if (!entry.isActive || entry.isPaused) return@flow
        delay(1000 - worked.inWholeMilliseconds % 1000)
    }
}
