package com.taicedtea.timely.time

import com.taicedtea.timely.model.Pause
import com.taicedtea.timely.model.TimeEntry
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.ZERO
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TimeMathTest {
    private val t0 = Instant.parse("2026-08-24T15:00:00Z")

    private fun entry(
        id: Long,
        jobId: Long?,
        start: Instant,
        length: Duration?,
    ) = TimeEntry(id, jobId, start, length?.let { start + it }, notes = null, createdAt = start)

    @Test
    fun elapsedIsNowMinusStart() {
        assertEquals(2.hours + 23.minutes + 46.seconds, elapsed(t0, t0 + 2.hours + 23.minutes + 46.seconds))
    }

    @Test
    fun elapsedNeverGoesNegativeWhenClockJumpsBack() {
        assertEquals(ZERO, elapsed(t0, t0 - 5.minutes))
    }

    @Test
    fun runningEntryDurationCountsUpToNow() {
        val running = entry(1, 1, t0, length = null)
        assertEquals(10.minutes, running.duration(now = t0 + 10.minutes))
    }

    @Test
    fun finishedEntryDurationIgnoresNow() {
        val done = entry(1, 1, t0, 30.minutes)
        assertEquals(30.minutes, done.duration(now = t0 + 5.hours))
    }

    @Test
    fun totalSkipsRunningEntries() {
        val entries = listOf(
            entry(1, 1, t0, 1.hours),
            entry(2, 1, t0 + 2.hours, 30.minutes),
            entry(3, 1, t0 + 4.hours, null),
        )
        assertEquals(90.minutes, totalOf(entries))
    }

    @Test
    fun totalsAreGroupedByJobAndSkipUnassigned() {
        val entries = listOf(
            entry(1, jobId = 1, t0, 1.hours),
            entry(2, jobId = 2, t0, 15.minutes),
            entry(3, jobId = 1, t0, 2.hours),
            entry(4, jobId = null, t0, 8.hours),
        )
        assertEquals(mapOf(1L to 3.hours, 2L to 15.minutes), totalsByJob(entries))
    }

    @Test
    fun entriesAreBucketedByLocalStartDay() {
        // 23:30 in New York on Aug 24 is 03:30 UTC on Aug 25.
        val lateNight = entry(1, 1, Instant.parse("2026-08-25T03:30:00Z"), 1.hours)
        val morning = entry(2, 1, Instant.parse("2026-08-25T13:00:00Z"), 1.hours)
        val byDay = entriesByDay(listOf(lateNight, morning), TimeZone.of("America/New_York"))
        assertEquals(listOf(lateNight), byDay[LocalDate(2026, 8, 24)])
        assertEquals(listOf(morning), byDay[LocalDate(2026, 8, 25)])
    }

    @Test
    fun clockReadoutPadsEachPart() {
        assertEquals("00:00:00", ZERO.toClockParts().format())
        assertEquals("02:23:46", (2.hours + 23.minutes + 46.seconds).toClockParts().format())
        assertEquals(ClockParts(2, 23, 46), (2.hours + 23.minutes + 46.seconds).toClockParts())
    }

    @Test
    fun clockReadoutDropsMillisAndGrowsPastNinetyNineHours() {
        assertEquals("00:00:01", 1999.milliseconds.toClockParts().format())
        assertEquals("123:04:05", (123.hours + 4.minutes + 5.seconds).toClockParts().format())
    }

    @Test
    fun totalFormatting() {
        assertEquals("0 min", ZERO.formatTotal())
        assertEquals("45 min", 45.minutes.formatTotal())
        assertEquals("1 hr", 1.hours.formatTotal())
        assertEquals("1.5 hrs", 90.minutes.formatTotal())
        assertEquals("12 hrs", (12.hours + 1.minutes).formatTotal())
        assertEquals("234 hrs", 234.hours.formatTotal())
    }

    @Test
    fun countingFromIsStartWhenNeverPaused() {
        val running = entry(1, 1, t0, length = null)
        assertEquals(t0, running.countingFrom(now = t0 + 10.minutes))
    }

    @Test
    fun countingFromSkipsFinishedPauses() {
        val running = entry(1, 1, t0, length = null).copy(
            pauses = listOf(Pause(1, 1, t0 + 5.minutes, resumedAt = t0 + 8.minutes)),
        )
        val now = t0 + 20.minutes
        val from = running.countingFrom(now)!!
        assertEquals(t0 + 3.minutes, from)
        assertEquals(running.duration(now), now - from)
    }

    @Test
    fun countingFromIsNullWhilePausedOrFinished() {
        val paused = entry(1, 1, t0, length = null).copy(pauses = listOf(Pause(1, 1, t0 + 5.minutes, resumedAt = null)))
        assertNull(paused.countingFrom(t0 + 10.minutes))
        assertNull(entry(2, 1, t0, 30.minutes).countingFrom(t0 + 1.hours))
    }
}
