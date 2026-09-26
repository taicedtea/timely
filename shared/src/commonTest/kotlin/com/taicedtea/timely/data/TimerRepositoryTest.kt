package com.taicedtea.timely.data

import com.taicedtea.timely.time.duration
import com.taicedtea.timely.time.elapsed
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TimerRepositoryTest {

    private suspend fun TestGraph.oneJob(): Long {
        val client = clients.addClient("Totim", "#FFB385")
        return jobs.addJob(client.id, "iOS App", null, "#9CCBEB").id
    }

    @Test
    fun startCreatesAnActiveEntryWithOnlyAStartTime() = runTest {
        val g = TestGraph()
        val jobId = g.oneJob()
        val entry = assertIs<StartResult.Started>(g.timer.start(jobId)).entry
        assertEquals(jobId, entry.jobId)
        assertEquals(g.clock.now, entry.startedAt)
        assertNull(entry.endedAt)
        assertEquals(entry, g.timer.observeActiveEntry().first())
    }

    @Test
    fun onlyOneTimerCanRunAtATime() = runTest {
        val g = TestGraph()
        val jobId = g.oneJob()
        val first = assertIs<StartResult.Started>(g.timer.start(jobId)).entry
        g.clock.advance(5.minutes)

        val second = g.timer.start(null)
        assertEquals(StartResult.AlreadyRunning(first), second)
    }

    @Test
    fun aNewTimerCanStartAfterTheLastOneEnds() = runTest {
        val g = TestGraph()
        val jobId = g.oneJob()
        val first = assertIs<StartResult.Started>(g.timer.start(jobId)).entry
        g.timer.stop(first.id)
        assertIs<StartResult.Started>(g.timer.start(jobId))
    }

    @Test
    fun elapsedTimeSurvivesAppKill() = runTest {
        // Start in one "session", then build fresh repositories on the same database,
        // the way a relaunch would, and check the timer is still counting from its start.
        val g = TestGraph()
        val jobId = g.oneJob()
        g.timer.start(jobId)
        g.clock.advance(2.hours + 23.minutes + 46.seconds)

        val relaunched = TimerRepository(g.db, g.clock, kotlinx.coroutines.Dispatchers.Unconfined)
        val active = assertNotNull(relaunched.getActiveEntry())
        assertEquals(2.hours + 23.minutes + 46.seconds, elapsed(active.startedAt, g.clock.now()))
    }

    @Test
    fun stopSetsEndedAtToNow() = runTest {
        val g = TestGraph()
        val jobId = g.oneJob()
        val entry = assertIs<StartResult.Started>(g.timer.start(jobId)).entry
        g.clock.advance(45.minutes)

        val stopped = g.timer.stop(entry.id)
        assertEquals(g.clock.now, stopped.endedAt)
        assertEquals(45.minutes, stopped.duration(g.clock.now()))
        assertNull(g.timer.getActiveEntry())
    }

    @Test
    fun stoppingTwiceKeepsTheFirstEndTime() = runTest {
        val g = TestGraph()
        val jobId = g.oneJob()
        val entry = assertIs<StartResult.Started>(g.timer.start(jobId)).entry
        g.clock.advance(10.minutes)
        val first = g.timer.stop(entry.id)
        g.clock.advance(10.minutes)
        val second = g.timer.stop(entry.id)
        assertEquals(first.endedAt, second.endedAt)
    }

    @Test
    fun stopNeverEndsBeforeTheStartWhenClockJumpsBack() = runTest {
        val g = TestGraph()
        val jobId = g.oneJob()
        val entry = assertIs<StartResult.Started>(g.timer.start(jobId)).entry
        g.clock.advance((-3).minutes)
        val stopped = g.timer.stop(entry.id)
        assertEquals(entry.startedAt, stopped.endedAt)
    }

    @Test
    fun notesAreTrimmedAndBlankNotesAreCleared() = runTest {
        val g = TestGraph()
        val jobId = g.oneJob()
        val entry = assertIs<StartResult.Started>(g.timer.start(jobId)).entry
        g.timer.stop(entry.id)

        g.timer.setNotes(entry.id, "  Built the timer screen \n")
        assertEquals("Built the timer screen", g.timer.getEntry(entry.id)?.notes)
        g.timer.setNotes(entry.id, "   ")
        assertNull(g.timer.getEntry(entry.id)?.notes)
    }

    @Test
    fun resumeLastJobStartsTheMostRecentlyTimedJob() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB385")
        val ios = g.jobs.addJob(client.id, "iOS App", null, "#9CCBEB")
        val web = g.jobs.addJob(client.id, "Web App", null, "#9CCBEB")
        g.timeOn(ios.id, 1.hours)
        g.timeOn(web.id, 1.hours)

        val resumed = assertIs<StartResult.Started>(g.timer.resumeLastJob()).entry
        assertEquals(web.id, resumed.jobId)
    }

    @Test
    fun resumeWithNothingTimedYet() = runTest {
        val g = TestGraph()
        g.oneJob()
        assertEquals(StartResult.NoLastJob, g.timer.resumeLastJob())
    }

    @Test
    fun resumeWhileATimerIsRunningShowsTheRunningOne() = runTest {
        val g = TestGraph()
        val jobId = g.oneJob()
        g.timeOn(jobId, 1.hours)
        val running = assertIs<StartResult.Started>(g.timer.start(null)).entry
        assertEquals(StartResult.AlreadyRunning(running), g.timer.resumeLastJob())
    }

    @Test
    fun quickTimerStartsUnassignedAndCanBeAssignedLater() = runTest {
        val g = TestGraph()
        val jobId = g.oneJob()
        val quick = assertIs<StartResult.Started>(g.timer.start(null)).entry
        assertNull(quick.jobId)

        g.clock.advance(20.minutes)
        g.timer.stop(quick.id)
        g.timer.assignJob(quick.id, jobId)

        assertEquals(jobId, g.timer.getEntry(quick.id)?.jobId)
        val clientId = g.jobs.getJob(jobId)!!.clientId
        assertEquals(20.minutes, g.jobs.observeJobsWithTotals(clientId).first().single().total)
    }

    @Test
    fun startOnAMissingJobFails() = runTest {
        val g = TestGraph()
        assertFailsWith<IllegalArgumentException> { g.timer.start(jobId = 42) }
        assertNull(g.timer.getActiveEntry())
    }

    @Test
    fun editedTimesChangeTheDerivedTotal() = runTest {
        val g = TestGraph()
        val jobId = g.oneJob()
        val entry = assertIs<StartResult.Started>(g.timer.start(jobId)).entry
        g.clock.advance(1.hours)
        g.timer.stop(entry.id)
        g.clock.advance(1.hours)

        // Forgot to stop earlier: trim the entry down to 30 minutes.
        g.timer.updateTimes(entry.id, entry.startedAt, entry.startedAt + 30.minutes)
        val clientId = g.jobs.getJob(jobId)!!.clientId
        assertEquals(30.minutes, g.jobs.observeJobsWithTotals(clientId).first().single().total)
    }

    @Test
    fun editsCantEndBeforeTheStartOrInTheFuture() = runTest {
        val g = TestGraph()
        val jobId = g.oneJob()
        val entry = assertIs<StartResult.Started>(g.timer.start(jobId)).entry
        g.clock.advance(1.hours)
        g.timer.stop(entry.id)

        assertFailsWith<IllegalArgumentException> {
            g.timer.updateTimes(entry.id, entry.startedAt, entry.startedAt - 1.minutes)
        }
        assertFailsWith<IllegalArgumentException> {
            g.timer.updateTimes(entry.id, entry.startedAt, g.clock.now() + 1.minutes)
        }
    }

    @Test
    fun deletingAnEntryRemovesItsTime() = runTest {
        val g = TestGraph()
        val jobId = g.oneJob()
        val entry = assertIs<StartResult.Started>(g.timer.start(jobId)).entry
        g.clock.advance(1.hours)
        g.timer.stop(entry.id)
        g.timer.deleteEntry(entry.id)
        assertTrue(g.timer.observeEntriesForJob(jobId).first().isEmpty())
    }

    @Test
    fun entriesStartedBetweenIsHalfOpen() = runTest {
        val g = TestGraph()
        val jobId = g.oneJob()
        val dayStart = g.clock.now()
        g.timeOn(jobId, 1.hours)
        val nextDay = dayStart + 24.hours
        g.clock.now = nextDay
        g.timeOn(jobId, 1.hours)

        assertEquals(1, g.timer.observeEntriesStartedBetween(dayStart, nextDay).first().size)
    }
}

class EndAtTest {
    @Test
    fun endsWhenTheHoldFinishedNotWhenNotesWereSubmitted() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB186")
        val job = g.jobs.addJob(client.id, "iOS App", null, "#FFB186")
        val entry = assertIs<StartResult.Started>(g.timer.start(job.id)).entry
        g.clock.advance(1.hours)
        val holdFinished = g.clock.now()
        g.clock.advance(3.minutes) // writing notes

        val done = g.timer.stop(entry.id, at = holdFinished)
        assertEquals(holdFinished, done.endedAt)
        assertEquals(1.hours, done.duration(g.clock.now()))
    }

    @Test
    fun anEndTimeInTheFutureIsClampedToNow() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB186")
        val job = g.jobs.addJob(client.id, "iOS App", null, "#FFB186")
        val entry = assertIs<StartResult.Started>(g.timer.start(job.id)).entry
        g.clock.advance(10.minutes)
        val done = g.timer.stop(entry.id, at = g.clock.now() + 1.hours)
        assertEquals(g.clock.now(), done.endedAt)
    }
}
