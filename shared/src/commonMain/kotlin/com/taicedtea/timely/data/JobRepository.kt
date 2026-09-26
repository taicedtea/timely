package com.taicedtea.timely.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.taicedtea.timely.db.TimelyDatabase
import com.taicedtea.timely.model.Client
import com.taicedtea.timely.model.Job
import com.taicedtea.timely.model.JobWithTotal
import com.taicedtea.timely.model.RecentJob
import com.taicedtea.timely.time.totalsByJob
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.ZERO

class JobRepository(
    private val db: TimelyDatabase,
    private val clock: Clock,
    private val dispatcher: CoroutineDispatcher,
) {
    private val queries = db.jobQueries

    fun observeJobs(clientId: Long): Flow<List<Job>> =
        queries.selectActiveByClient(clientId).asFlow().mapToList(dispatcher)
            .map { rows -> rows.map { it.toModel() } }

    /** A client's jobs, each with its total time worked (pauses excluded). Re-emits whenever a job, entry, or pause changes. */
    fun observeJobsWithTotals(clientId: Long): Flow<List<JobWithTotal>> {
        val entries = combine(
            db.timeEntryQueries.selectByClient(clientId).asFlow().mapToList(dispatcher),
            db.pauseQueries.selectByClient(clientId).asFlow().mapToList(dispatcher),
        ) { rows, pauses -> rows.withPauses(pauses) }
        return combine(observeJobs(clientId), entries) { jobs, clientEntries ->
            val totals = totalsByJob(clientEntries)
            jobs.map { job -> JobWithTotal(job, totals[job.id] ?: ZERO) }
        }
    }

    fun observeJob(id: Long): Flow<Job?> =
        queries.selectById(id).asFlow().mapToOneOrNull(dispatcher).map { it?.toModel() }

    /** Most recently timed jobs first. The first one is the "last job" Home can resume. */
    fun observeRecentJobs(limit: Int = RECENT_LIMIT): Flow<List<RecentJob>> =
        queries.selectRecent(limit.toLong()).asFlow().mapToList(dispatcher)
            .map { rows -> rows.map { it.toModel() } }

    suspend fun getJob(id: Long): Job? = withContext(dispatcher) {
        queries.selectById(id).executeAsOneOrNull()?.toModel()
    }

    suspend fun getLastJob(): RecentJob? = withContext(dispatcher) {
        queries.selectRecent(1).executeAsOneOrNull()?.toModel()
    }

    suspend fun addJob(clientId: Long, name: String, description: String?, colorHex: String): Job = withContext(dispatcher) {
        val cleanName = requireName(name)
        val cleanColor = requireColorHex(colorHex)
        val id = queries.transactionWithResult {
            requireNotNull(db.clientQueries.selectById(clientId).executeAsOneOrNull()) {
                "No client with id $clientId"
            }
            queries.insert(clientId, cleanName, description.cleaned(), cleanColor, clock.now().toEpochMilliseconds())
            queries.lastInsertedId().executeAsOne()
        }
        queries.selectById(id).executeAsOne().toModel()
    }

    suspend fun updateJob(id: Long, name: String, description: String?, colorHex: String) = withContext(dispatcher) {
        queries.update(requireName(name), description.cleaned(), requireColorHex(colorHex), id)
    }

    suspend fun setArchived(id: Long, archived: Boolean) = withContext(dispatcher) {
        queries.setArchived(archived.toFlag(), id)
    }

    /** Permanently deletes the job with all of its sessions and pauses. The UI confirms first. */
    suspend fun deleteJob(id: Long) = withContext(dispatcher) {
        db.transaction {
            db.pauseQueries.deleteByJob(id)
            db.timeEntryQueries.deleteByJob(id)
            queries.delete(id)
        }
    }

    /** Takes a job out of Recent. Its history stays, and it comes back the next time it's timed. */
    suspend fun hideFromRecent(id: Long) = withContext(dispatcher) {
        queries.hideFromRecent(clock.now().toEpochMilliseconds(), id)
    }

    companion object {
        const val RECENT_LIMIT = 10
    }
}

private fun com.taicedtea.timely.db.SelectRecent.toModel() = RecentJob(
    job = Job(
        id = id,
        clientId = clientId,
        name = name,
        description = description,
        colorHex = colorHex,
        createdAt = createdAt.toInstant(),
        archived = archived == 1L,
    ),
    client = Client(
        id = clientId,
        name = clientName,
        colorHex = clientColorHex,
        createdAt = clientCreatedAt.toInstant(),
        archived = clientArchived == 1L,
    ),
    lastUsedAt = requireNotNull(lastUsedAt).toInstant(),
)
