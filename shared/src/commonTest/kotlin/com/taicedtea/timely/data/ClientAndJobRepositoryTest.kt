package com.taicedtea.timely.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.ZERO
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class ClientAndJobRepositoryTest {

    @Test
    fun addClientTrimsNameAndNormalizesColor() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("  Totim ", "#ffb385")
        assertEquals("Totim", client.name)
        assertEquals("#FFB385", client.colorHex)
        assertEquals(listOf(client), g.clients.observeClients().first())
    }

    @Test
    fun blankNameOrBadColorIsRejected() = runTest {
        val g = TestGraph()
        assertFailsWith<IllegalArgumentException> { g.clients.addClient("   ", "#FFB385") }
        assertFailsWith<IllegalArgumentException> { g.clients.addClient("Totim", "orange") }
    }

    @Test
    fun archivedClientsLeaveTheList() = runTest {
        val g = TestGraph()
        val totim = g.clients.addClient("Totim", "#FFB385")
        val sd = g.clients.addClient("Search & Design", "#6A9B7A")
        g.clients.setArchived(totim.id, true)
        assertEquals(listOf(sd), g.clients.observeClients().first())
    }

    @Test
    fun blankDescriptionIsStoredAsNull() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB385")
        val job = g.jobs.addJob(client.id, "Web App", "   ", "#9CCBEB")
        assertNull(job.description)
    }

    @Test
    fun jobNeedsAnExistingClient() = runTest {
        val g = TestGraph()
        assertFailsWith<IllegalArgumentException> { g.jobs.addJob(clientId = 99, name = "Ghost", description = null, colorHex = "#9CCBEB") }
    }

    @Test
    fun jobTotalsAreDerivedFromFinishedEntries() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB385")
        val mobile = g.jobs.addJob(client.id, "Mobile App", "iOS and Android App, KMP", "#9CCBEB")
        val web = g.jobs.addJob(client.id, "Web App", "Desktop app", "#9CCBEB")

        g.timeOn(mobile.id, 2.hours)
        g.timeOn(mobile.id, 30.minutes)
        // A running timer on web shouldn't count toward its total yet.
        g.timer.start(web.id)
        g.clock.advance(1.hours)

        val totals = g.jobs.observeJobsWithTotals(client.id).first().associate { it.job.name to it.total }
        assertEquals(mapOf("Mobile App" to 2.5.hours, "Web App" to ZERO), totals)
    }

    @Test
    fun totalsOnlyIncludeThatClientsJobs() = runTest {
        val g = TestGraph()
        val totim = g.clients.addClient("Totim", "#FFB385")
        val other = g.clients.addClient("Search & Design", "#6A9B7A")
        val totimJob = g.jobs.addJob(totim.id, "iOS App", null, "#9CCBEB")
        val otherJob = g.jobs.addJob(other.id, "Site", null, "#9CCBEB")
        g.timeOn(totimJob.id, 1.hours)
        g.timeOn(otherJob.id, 3.hours)

        val totals = g.jobs.observeJobsWithTotals(totim.id).first()
        assertEquals(1, totals.size)
        assertEquals(1.hours, totals.single().total)
    }

    @Test
    fun recentJobsAreNewestFirstAndCapped() = runTest {
        val g = TestGraph()
        val totim = g.clients.addClient("Totim", "#FFB385")
        val sd = g.clients.addClient("Search & Design", "#6A9B7A")
        val a = g.jobs.addJob(totim.id, "iOS App", null, "#9CCBEB")
        val b = g.jobs.addJob(sd.id, "Brand", null, "#9CCBEB")
        val c = g.jobs.addJob(sd.id, "Site", null, "#9CCBEB")
        val d = g.jobs.addJob(totim.id, "Web App", null, "#9CCBEB")

        g.timeOn(a.id, 10.minutes)
        g.timeOn(b.id, 10.minutes)
        g.timeOn(c.id, 10.minutes)
        g.timeOn(a.id, 10.minutes) // a used again, now most recent
        g.timeOn(d.id, 10.minutes)

        val recent = g.jobs.observeRecentJobs(limit = 3).first()
        assertEquals(listOf("Web App", "iOS App", "Site"), recent.map { it.job.name })
        assertEquals("Totim", recent.first().client.name)
    }

    @Test
    fun recentSkipsArchivedJobsAndClients() = runTest {
        val g = TestGraph()
        val totim = g.clients.addClient("Totim", "#FFB385")
        val sd = g.clients.addClient("Search & Design", "#6A9B7A")
        val a = g.jobs.addJob(totim.id, "iOS App", null, "#9CCBEB")
        val b = g.jobs.addJob(sd.id, "Brand", null, "#9CCBEB")
        val c = g.jobs.addJob(totim.id, "Web App", null, "#9CCBEB")
        g.timeOn(a.id, 10.minutes)
        g.timeOn(b.id, 10.minutes)
        g.timeOn(c.id, 10.minutes)

        g.jobs.setArchived(c.id, true)
        g.clients.setArchived(sd.id, true)

        assertEquals(listOf("iOS App"), g.jobs.observeRecentJobs().first().map { it.job.name })
        assertEquals("iOS App", g.jobs.getLastJob()?.job?.name)
    }

    @Test
    fun noRecentJobsBeforeAnythingIsTimed() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB385")
        g.jobs.addJob(client.id, "iOS App", null, "#9CCBEB")
        assertTrue(g.jobs.observeRecentJobs().first().isEmpty())
        assertNull(g.jobs.getLastJob())
    }
}

/** Runs a timer on [jobId] for [length], then leaves a small gap before the next one. */
internal suspend fun TestGraph.timeOn(jobId: Long, length: kotlin.time.Duration) {
    val started = timer.start(jobId) as StartResult.Started
    clock.advance(length)
    timer.stop(started.entry.id)
    clock.advance(1.minutes)
}

class JobColorTest {
    @Test
    fun jobColorIsStoredNormalized() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB385")
        val job = g.jobs.addJob(client.id, "iOS App", null, "#3e625f")
        assertEquals("#3E625F", job.colorHex)
        g.jobs.updateJob(job.id, "iOS App", null, "#F4A6B7")
        assertEquals("#F4A6B7", g.jobs.getJob(job.id)?.colorHex)
    }

    @Test
    fun badJobColorIsRejected() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB385")
        assertFailsWith<IllegalArgumentException> { g.jobs.addJob(client.id, "iOS App", null, "blue") }
    }
}

class HideFromRecentTest {
    @Test
    fun hiddenJobLeavesRecentUntilItsTimedAgain() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB186")
        val ios = g.jobs.addJob(client.id, "iOS App", null, "#FFB186")
        val web = g.jobs.addJob(client.id, "Web App", null, "#C3B1E9")
        g.timeOn(ios.id, 10.minutes)
        g.timeOn(web.id, 10.minutes)

        g.jobs.hideFromRecent(web.id)
        assertEquals(listOf("iOS App"), g.jobs.observeRecentJobs().first().map { it.job.name })

        g.timeOn(web.id, 10.minutes)
        assertEquals(listOf("Web App", "iOS App"), g.jobs.observeRecentJobs().first().map { it.job.name })
    }

    @Test
    fun resumeSkipsAJobSwipedOutOfRecent() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB186")
        val ios = g.jobs.addJob(client.id, "iOS App", null, "#FFB186")
        val web = g.jobs.addJob(client.id, "Web App", null, "#C3B1E9")
        g.timeOn(ios.id, 10.minutes)
        g.timeOn(web.id, 10.minutes)
        g.jobs.hideFromRecent(web.id)

        val resumed = g.timer.resumeLastJob() as StartResult.Started
        assertEquals(ios.id, resumed.entry.jobId)
    }

    @Test
    fun hidingKeepsHistoryAndTotals() = runTest {
        val g = TestGraph()
        val client = g.clients.addClient("Totim", "#FFB186")
        val ios = g.jobs.addJob(client.id, "iOS App", null, "#FFB186")
        g.timeOn(ios.id, 1.hours)
        g.jobs.hideFromRecent(ios.id)
        assertEquals(1.hours, g.jobs.observeJobsWithTotals(client.id).first().single().total)
    }
}
