package com.taicedtea.timely.data

import com.taicedtea.timely.time.duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class PauseTest {

    private suspend fun TestGraph.startJob(): Pair<Long, Long> {
        val client = clients.addClient("Totim", "#FFB186")
        val job = jobs.addJob(client.id, "iOS App", null, "#9CCBEB")
        val entry = assertIs<StartResult.Started>(timer.start(job.id)).entry
        return job.id to entry.id
    }

    @Test
    fun pausedTimeIsLeftOutOfTheSession() = runTest {
        val g = TestGraph()
        val (_, entryId) = g.startJob()
        g.clock.advance(30.minutes)
        g.timer.pause(entryId)
        g.clock.advance(12.minutes)
        g.timer.resume(entryId)
        g.clock.advance(15.minutes)
        val done = g.timer.stop(entryId)

        assertEquals(45.minutes, done.duration(g.clock.now()))
        val pause = done.pauses.single()
        assertEquals(12.minutes, pause.resumedAt!! - pause.pausedAt)
    }

    @Test
    fun theClockStandsStillWhilePaused() = runTest {
        val g = TestGraph()
        val (_, entryId) = g.startJob()
        g.clock.advance(10.minutes)
        g.timer.pause(entryId)

        val paused = g.timer.getActiveEntry()!!
        assertTrue(paused.isPaused)
        assertEquals(10.minutes, paused.duration(g.clock.now()))
        g.clock.advance(1.hours)
        assertEquals(10.minutes, paused.duration(g.clock.now()))
    }

    @Test
    fun multiplePausesAreAllRecorded() = runTest {
        val g = TestGraph()
        val (_, entryId) = g.startJob()
        repeat(3) {
            g.clock.advance(20.minutes)
            g.timer.pause(entryId)
            g.clock.advance(5.minutes)
            g.timer.resume(entryId)
        }
        val done = g.timer.stop(entryId)
        assertEquals(3, done.pauses.size)
        assertEquals(60.minutes, done.duration(g.clock.now()))
    }

    @Test
    fun endingWhilePausedClosesThePauseAtTheEnd() = runTest {
        val g = TestGraph()
        val (_, entryId) = g.startJob()
        g.clock.advance(40.minutes)
        g.timer.pause(entryId)
        g.clock.advance(20.minutes)
        val done = g.timer.stop(entryId)

        assertEquals(done.endedAt, done.pauses.single().resumedAt)
        assertEquals(40.minutes, done.duration(g.clock.now()))
        assertFalse(done.isPaused)
        assertNull(g.timer.getActiveEntry())
    }

    @Test
    fun pausingTwiceOrResumingWhileRunningDoesNothing() = runTest {
        val g = TestGraph()
        val (_, entryId) = g.startJob()
        g.timer.resume(entryId)
        g.timer.pause(entryId)
        g.clock.advance(1.minutes)
        g.timer.pause(entryId)
        assertEquals(1, g.timer.getEntry(entryId)!!.pauses.size)
    }

    @Test
    fun aPausedSessionStillBlocksOtherTimers() = runTest {
        val g = TestGraph()
        val (_, entryId) = g.startJob()
        g.timer.pause(entryId)
        val result = g.timer.start(null)
        assertIs<StartResult.AlreadyRunning>(result)
        assertTrue(result.active.isPaused)
    }

    @Test
    fun jobTotalsLeaveOutPauses() = runTest {
        val g = TestGraph()
        val (jobId, entryId) = g.startJob()
        g.clock.advance(1.hours)
        g.timer.pause(entryId)
        g.clock.advance(30.minutes)
        g.timer.resume(entryId)
        g.clock.advance(1.hours)
        g.timer.stop(entryId)

        val clientId = g.jobs.getJob(jobId)!!.clientId
        assertEquals(2.hours, g.jobs.observeJobsWithTotals(clientId).first().single().total)
    }

    @Test
    fun activeEntryFlowReflectsPauseAndResume() = runTest {
        val g = TestGraph()
        val (_, entryId) = g.startJob()
        assertFalse(g.timer.observeActiveEntry().first()!!.isPaused)
        g.timer.pause(entryId)
        assertTrue(g.timer.observeActiveEntry().first()!!.isPaused)
        g.timer.resume(entryId)
        assertFalse(g.timer.observeActiveEntry().first()!!.isPaused)
    }

    @Test
    fun deletingAnEntryRemovesItsPauses() = runTest {
        val g = TestGraph()
        val (jobId, entryId) = g.startJob()
        g.timer.pause(entryId)
        g.timer.stop(entryId)
        g.timer.deleteEntry(entryId)
        assertTrue(g.db.pauseQueries.selectByJob(jobId).executeAsList().isEmpty())
    }
}
