package com.taicedtea.timely.session

import com.taicedtea.timely.data.StartResult
import com.taicedtea.timely.data.TestGraph
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class LiveSessionsTest {
    private fun TestGraph.live() = LiveSessions(clients, jobs, timer, clock)

    @Test
    fun nothingToShowOnAFreshInstall() = runTest {
        val snapshot = TestGraph().live().observe().first()
        assertNull(snapshot.active)
        assertNull(snapshot.lastJob)
    }

    @Test
    fun aRunningSessionCountsFromItsStart() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB186")
        val job = g.jobs.addJob(client.id, "iOS App", null, "#9CCBEB")
        val entry = assertIs<StartResult.Started>(g.timer.start(job.id)).entry
        g.clock.advance(10.minutes)

        val active = assertNotNull(g.live().observe().first().active)
        assertEquals("Totim", active.clientName)
        assertEquals("iOS App", active.jobName)
        assertEquals(entry.startedAt.toEpochMilliseconds(), active.countingFromEpochMillis)
        assertEquals(10.minutes.inWholeMilliseconds, active.workedMillis)
        assertEquals("#9CCBEB", active.colors.backgroundHex)
        assertTrue(active.colors.isLight)
    }

    @Test
    fun aPausedSessionStopsCounting() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB186")
        val job = g.jobs.addJob(client.id, "iOS App", null, "#9CCBEB")
        val entry = assertIs<StartResult.Started>(g.timer.start(job.id)).entry
        g.clock.advance(10.minutes)
        g.timer.pause(entry.id)
        g.clock.advance(5.minutes)

        val active = assertNotNull(g.live().observe().first().active)
        assertTrue(active.isPaused)
        assertNull(active.countingFromEpochMillis)
        assertEquals(10.minutes.inWholeMilliseconds, active.workedMillis)
    }

    @Test
    fun resumeStartsTheLastJobAndAQuickTimerHasNoJob() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB186")
        val job = g.jobs.addJob(client.id, "iOS App", null, "#9CCBEB")
        val first = assertIs<StartResult.Started>(g.timer.start(job.id)).entry
        g.timer.stop(first.id)

        val live = g.live()
        assertEquals("iOS App", live.observe().first().lastJob?.jobName)
        assertEquals(job.id, live.resumeLastJob())
        assertEquals(job.id, live.observe().first().active?.jobId)
    }

    @Test
    fun resumeWithNothingTimedYetDoesNothing() = runTest {
        assertNull(TestGraph().live().resumeLastJob())
    }
}
