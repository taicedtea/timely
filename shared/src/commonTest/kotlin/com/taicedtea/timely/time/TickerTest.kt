package com.taicedtea.timely.time

import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TickerTest {
    /** A clock that moves with the test's virtual time, starting at [start]. */
    private fun TestScope.virtualClock(start: Instant) = object : Clock {
        override fun now() = start + currentTime.milliseconds
    }

    @Test
    fun firstTickIsImmediateThenLandsOnEachMinute() = runTest {
        val clock = virtualClock(Instant.parse("2026-08-24T15:20:20.500Z"))
        val ticks = clock.ticks(1.minutes).take(3).map { it.toString() }.toList()
        assertEquals(
            listOf("2026-08-24T15:20:20.500Z", "2026-08-24T15:21:00Z", "2026-08-24T15:22:00Z"),
            ticks,
        )
    }

    @Test
    fun secondTicksLandOnWholeSeconds() = runTest {
        val clock = virtualClock(Instant.parse("2026-08-24T15:20:00.250Z"))
        val ticks = clock.ticks(1.seconds).take(3).map { it.toString() }.toList()
        assertEquals(
            listOf("2026-08-24T15:20:00.250Z", "2026-08-24T15:20:01Z", "2026-08-24T15:20:02Z"),
            ticks,
        )
    }
}

class WorkedTicksTest {
    private val start = Instant.parse("2026-08-24T15:20:00Z")

    private fun TestScope.clockAt(offset: kotlin.time.Duration) = object : Clock {
        override fun now() = start + offset + currentTime.milliseconds
    }

    @Test
    fun runningEntryTicksOnWholeSecondsOfWork() = runTest {
        // 10.4s into the session, so the next flip is 0.6s away.
        val clock = clockAt(10_400.milliseconds)
        val entry = com.taicedtea.timely.model.TimeEntry(1, 1, start, null, null, start)
        val ticks = clock.workedTicks(entry).take(3).map { it.inWholeSeconds }.toList()
        assertEquals(listOf(10L, 11L, 12L), ticks)
    }

    @Test
    fun pausedEntryEmitsOnceAndStops() = runTest {
        val clock = clockAt(5.minutes)
        val pause = com.taicedtea.timely.model.Pause(1, 1, start + 2.minutes, null)
        val entry = com.taicedtea.timely.model.TimeEntry(1, 1, start, null, null, start, listOf(pause))
        assertEquals(listOf(2L), clock.workedTicks(entry).map { it.inWholeMinutes }.toList())
    }
}
