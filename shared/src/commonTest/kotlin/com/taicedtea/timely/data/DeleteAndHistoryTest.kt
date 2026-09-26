package com.taicedtea.timely.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class DeleteAndHistoryTest {

    /** Totim (2 jobs, with sessions and a pause) and Search & Design (1 job, 1 session). */
    private suspend fun TestGraph.twoClients(): Triple<Long, Long, Long> {
        val totim = clients.addClient("Totim", "#FFB186")
        val sd = clients.addClient("Search & Design", "#75B1E1")
        val ios = jobs.addJob(totim.id, "iOS App", null, "#FFB186")
        val web = jobs.addJob(totim.id, "Web App", null, "#C3B1E9")
        val brand = jobs.addJob(sd.id, "Brand", null, "#3F5470")
        val started = timer.start(ios.id) as StartResult.Started
        clock.advance(20.minutes)
        timer.pause(started.entry.id)
        clock.advance(5.minutes)
        timer.resume(started.entry.id)
        clock.advance(20.minutes)
        timer.stop(started.entry.id)
        timeOn(web.id, 1.hours)
        timeOn(brand.id, 2.hours)
        return Triple(totim.id, sd.id, ios.id)
    }

    @Test
    fun discardingTheActiveSessionLeavesNoTrace() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB186")
        val job = g.jobs.addJob(client.id, "Web App", null, "#C3B1E9")
        val started = g.timer.start(job.id) as StartResult.Started
        g.clock.advance(10.minutes)
        g.timer.pause(started.entry.id)

        g.timer.deleteEntry(started.entry.id)

        assertNull(g.timer.getActiveEntry())
        assertTrue(g.db.pauseQueries.selectAll().executeAsList().isEmpty())
        assertTrue(g.timer.observeHistory(null).first().isEmpty())
    }

    @Test
    fun deletingAClientRemovesEverythingItOwned() = runTest {
        val g = TestGraph()
        val (totimId, sdId, _) = g.twoClients()

        g.clients.deleteClient(totimId)

        assertNull(g.clients.getClient(totimId))
        assertTrue(g.jobs.observeJobs(totimId).first().isEmpty())
        assertTrue(g.db.pauseQueries.selectAll().executeAsList().isEmpty())
        // Only Search & Design's session is left.
        assertEquals(listOf("Brand"), g.timer.observeHistory(null).first().map { it.jobName })
        assertEquals(1, g.jobs.observeJobs(sdId).first().size)
    }

    @Test
    fun deletingAJobRemovesItsSessionsAndPauses() = runTest {
        val g = TestGraph()
        val (totimId, _, iosId) = g.twoClients()

        g.jobs.deleteJob(iosId)

        assertNull(g.jobs.getJob(iosId))
        assertTrue(g.db.pauseQueries.selectAll().executeAsList().isEmpty())
        assertEquals(listOf("Web App"), g.jobs.observeJobsWithTotals(totimId).first().map { it.job.name })
        assertEquals(listOf("Brand", "Web App"), g.timer.observeHistory(null).first().map { it.jobName })
    }

    @Test
    fun deletingTheJobOfARunningSessionEndsIt() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB186")
        val job = g.jobs.addJob(client.id, "iOS App", null, "#FFB186")
        g.timer.start(job.id)
        g.jobs.deleteJob(job.id)
        assertNull(g.timer.getActiveEntry())
    }

    @Test
    fun historyIsFinishedSessionsNewestFirstWithNames() = runTest {
        val g = TestGraph()
        val (totimId, _, _) = g.twoClients()
        val client = g.clients.getClient(totimId)!!
        g.timer.start(g.jobs.observeJobs(totimId).first().first().id) // running: not in history

        val all = g.timer.observeHistory(null).first()
        assertEquals(listOf("Brand", "Web App", "iOS App"), all.map { it.jobName })
        assertTrue(all.all { it.entry.endedAt != null })

        val totimOnly = g.timer.observeHistory(totimId).first()
        assertEquals(listOf("Web App", "iOS App"), totimOnly.map { it.jobName })
        assertEquals(client.name, totimOnly.first().clientName)
        assertEquals(1, totimOnly.last().entry.pauses.size)
    }
}
