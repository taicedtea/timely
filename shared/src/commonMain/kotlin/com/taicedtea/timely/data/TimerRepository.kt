package com.taicedtea.timely.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.taicedtea.timely.db.TimelyDatabase
import com.taicedtea.timely.model.HistoryEntry
import com.taicedtea.timely.model.TimeEntry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant
import com.taicedtea.timely.db.TimeEntry as TimeEntryRow

/** What happened when the user asked to start a timer. */
sealed interface StartResult {
    data class Started(val entry: TimeEntry) : StartResult

    /** Another session is active (running or paused). Only one can be active, so the caller should show it. */
    data class AlreadyRunning(val active: TimeEntry) : StartResult

    /** "Resume last job" was tapped, but nothing has been timed yet. */
    data object NoLastJob : StartResult
}

/**
 * Owns time entries, their pauses, and the timer rules:
 * - A timer is an entry with startedAt set and endedAt == null. Time worked is always
 *   computed from timestamps: now - startedAt - pauses.
 * - Only one entry can be active at a time. A paused entry still counts as active.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TimerRepository(
    private val db: TimelyDatabase,
    private val clock: Clock,
    private val dispatcher: CoroutineDispatcher,
) {
    private val queries = db.timeEntryQueries
    private val pauseQueries = db.pauseQueries

    /** The active entry (running or paused) with its pauses, or null when nothing is being timed. */
    fun observeActiveEntry(): Flow<TimeEntry?> =
        queries.selectActive().asFlow().mapToOneOrNull(dispatcher).flatMapLatest { row ->
            if (row == null) flowOf(null) else observeWithPauses(row)
        }

    fun observeEntry(id: Long): Flow<TimeEntry?> =
        queries.selectById(id).asFlow().mapToOneOrNull(dispatcher).flatMapLatest { row ->
            if (row == null) flowOf(null) else observeWithPauses(row)
        }

    /** A job's sessions, newest first, each with its pauses. */
    fun observeEntriesForJob(jobId: Long): Flow<List<TimeEntry>> =
        combine(
            queries.selectByJob(jobId).asFlow().mapToList(dispatcher),
            pauseQueries.selectByJob(jobId).asFlow().mapToList(dispatcher),
        ) { entries, pauses -> entries.withPauses(pauses) }

    /** Entries that started in [from, until). */
    fun observeEntriesStartedBetween(from: Instant, until: Instant): Flow<List<TimeEntry>> =
        queries.selectStartedBetween(from.toEpochMilliseconds(), until.toEpochMilliseconds())
            .asFlow().mapToList(dispatcher).map { rows -> rows.map { it.toModel(pausesOf(it.id)) } }

    /** Finished sessions, newest first, for one client or (with null) everyone. */
    fun observeHistory(clientId: Long?): Flow<List<HistoryEntry>> {
        val pauses = if (clientId == null) pauseQueries.selectAll() else pauseQueries.selectByClient(clientId)
        return combine(
            queries.selectHistory(clientId).asFlow().mapToList(dispatcher),
            pauses.asFlow().mapToList(dispatcher),
        ) { rows, pauseRows ->
            val byEntry = pauseRows.map { it.toModel() }.groupBy { it.entryId }
            rows.map { row ->
                HistoryEntry(
                    entry = TimeEntry(
                        id = row.id,
                        jobId = row.jobId,
                        startedAt = row.startedAt.toInstant(),
                        endedAt = row.endedAt?.toInstant(),
                        notes = row.notes,
                        createdAt = row.createdAt.toInstant(),
                        pauses = byEntry[row.id].orEmpty(),
                    ),
                    jobName = row.jobName,
                    jobColorHex = row.jobColorHex,
                    clientName = row.clientName,
                    clientColorHex = row.clientColorHex,
                )
            }
        }
    }

    suspend fun getActiveEntry(): TimeEntry? = withContext(dispatcher) {
        queries.selectActive().executeAsOneOrNull()?.let { it.toModel(pausesOf(it.id)) }
    }

    suspend fun getEntry(id: Long): TimeEntry? = withContext(dispatcher) {
        queries.selectById(id).executeAsOneOrNull()?.let { it.toModel(pausesOf(it.id)) }
    }

    /** Starts a timer on [jobId], or a Quick Timer when [jobId] is null. */
    suspend fun start(jobId: Long?): StartResult = withContext(dispatcher) {
        queries.transactionWithResult {
            val active = queries.selectActive().executeAsOneOrNull()
            if (active != null) return@transactionWithResult StartResult.AlreadyRunning(active.toModel(pausesOf(active.id)))

            if (jobId != null) {
                requireNotNull(db.jobQueries.selectById(jobId).executeAsOneOrNull()) { "No job with id $jobId" }
            }
            val now = clock.now().toEpochMilliseconds()
            queries.insert(jobId, now, now)
            val id = queries.lastInsertedId().executeAsOne()
            StartResult.Started(queries.selectById(id).executeAsOne().toModel())
        }
    }

    /** One-tap start on the most recently timed job. */
    suspend fun resumeLastJob(): StartResult = withContext(dispatcher) {
        val lastJobId = db.jobQueries.selectRecent(1).executeAsOneOrNull()?.id
            ?: return@withContext StartResult.NoLastJob
        start(lastJobId)
    }

    /** Pauses a running entry. Does nothing if it's already paused or has ended. */
    suspend fun pause(entryId: Long) = withContext(dispatcher) {
        queries.transaction {
            val entry = queries.selectById(entryId).executeAsOneOrNull() ?: return@transaction
            if (entry.endedAt != null || isPaused(entryId)) return@transaction
            pauseQueries.insert(entryId, maxOf(clock.now().toEpochMilliseconds(), entry.startedAt))
        }
    }

    /** Resumes a paused entry. Does nothing if it isn't paused. */
    suspend fun resume(entryId: Long) = withContext(dispatcher) {
        pauseQueries.closeOpen(resumedAt = clock.now().toEpochMilliseconds(), entryId = entryId)
    }

    /**
     * Ends the timer and returns the finished entry. [at] is when the user decided to end
     * (e.g. when the hold-to-end finished, before they wrote notes); it defaults to now and
     * can't be in the future. Ending while paused closes the pause at the same moment, so the
     * paused stretch doesn't count. Calling it on an entry that has already ended does
     * nothing, so a double tap can't move the end time.
     */
    suspend fun stop(entryId: Long, at: Instant? = null): TimeEntry = withContext(dispatcher) {
        queries.transactionWithResult {
            val entry = requireNotNull(queries.selectById(entryId).executeAsOneOrNull()) { "No entry with id $entryId" }
            if (entry.endedAt == null) {
                val now = clock.now().toEpochMilliseconds()
                val requested = at?.toEpochMilliseconds()?.coerceAtMost(now) ?: now
                // If the device clock moved backwards, end at the start rather than before it.
                val endedAt = maxOf(requested, entry.startedAt)
                pauseQueries.closeOpen(resumedAt = endedAt, entryId = entryId)
                queries.setEndedAt(endedAt, entryId)
            }
            queries.selectById(entryId).executeAsOne().toModel(pausesOf(entryId))
        }
    }

    suspend fun setNotes(entryId: Long, notes: String?) = withContext(dispatcher) {
        queries.setNotes(notes.cleaned(), entryId)
    }

    /** Attaches a Quick Timer entry (or moves any entry) to a job. */
    suspend fun assignJob(entryId: Long, jobId: Long) = withContext(dispatcher) {
        queries.transaction {
            requireNotNull(db.jobQueries.selectById(jobId).executeAsOneOrNull()) { "No job with id $jobId" }
            queries.setJob(jobId, entryId)
        }
    }

    /** Edits a finished entry's times from the calendar. */
    suspend fun updateTimes(entryId: Long, startedAt: Instant, endedAt: Instant) = withContext(dispatcher) {
        require(endedAt >= startedAt) { "An entry can't end before it starts" }
        require(endedAt <= clock.now()) { "An entry can't end in the future" }
        queries.updateTimes(startedAt.toEpochMilliseconds(), endedAt.toEpochMilliseconds(), entryId)
    }

    suspend fun deleteEntry(entryId: Long) = withContext(dispatcher) {
        queries.transaction {
            pauseQueries.deleteByEntry(entryId)
            queries.delete(entryId)
        }
    }

    private fun observeWithPauses(row: TimeEntryRow): Flow<TimeEntry> =
        pauseQueries.selectByEntry(row.id).asFlow().mapToList(dispatcher)
            .map { pauses -> row.toModel(pauses.map { it.toModel() }) }

    private fun pausesOf(entryId: Long) =
        pauseQueries.selectByEntry(entryId).executeAsList().map { it.toModel() }

    private fun isPaused(entryId: Long) =
        pauseQueries.selectByEntry(entryId).executeAsList().any { it.resumedAt == null }
}
