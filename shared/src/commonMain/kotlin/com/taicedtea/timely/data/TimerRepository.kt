package com.taicedtea.timely.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.taicedtea.timely.db.TimelyDatabase
import com.taicedtea.timely.model.TimeEntry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant

/** What happened when the user asked to start a timer. */
sealed interface StartResult {
    data class Started(val entry: TimeEntry) : StartResult

    /** Another timer is already running. Only one can run at a time, so the caller should show this one. */
    data class AlreadyRunning(val active: TimeEntry) : StartResult

    /** "Resume last job" was tapped, but nothing has been timed yet. */
    data object NoLastJob : StartResult
}

/**
 * Owns time entries and the timer rules:
 * - A timer is an entry with startedAt set and endedAt == null. Elapsed time is always now - startedAt.
 * - Only one timer can be active at a time.
 */
class TimerRepository(
    private val db: TimelyDatabase,
    private val clock: Clock,
    private val dispatcher: CoroutineDispatcher,
) {
    private val queries = db.timeEntryQueries

    fun observeActiveEntry(): Flow<TimeEntry?> =
        queries.selectActive().asFlow().mapToOneOrNull(dispatcher).map { it?.toModel() }

    fun observeEntry(id: Long): Flow<TimeEntry?> =
        queries.selectById(id).asFlow().mapToOneOrNull(dispatcher).map { it?.toModel() }

    fun observeEntriesForJob(jobId: Long): Flow<List<TimeEntry>> =
        queries.selectByJob(jobId).asFlow().mapToList(dispatcher).map { rows -> rows.map { it.toModel() } }

    /** Entries that started in [from, until). */
    fun observeEntriesStartedBetween(from: Instant, until: Instant): Flow<List<TimeEntry>> =
        queries.selectStartedBetween(from.toEpochMilliseconds(), until.toEpochMilliseconds())
            .asFlow().mapToList(dispatcher).map { rows -> rows.map { it.toModel() } }

    suspend fun getActiveEntry(): TimeEntry? = withContext(dispatcher) {
        queries.selectActive().executeAsOneOrNull()?.toModel()
    }

    suspend fun getEntry(id: Long): TimeEntry? = withContext(dispatcher) {
        queries.selectById(id).executeAsOneOrNull()?.toModel()
    }

    /** Starts a timer on [jobId], or a Quick Timer when [jobId] is null. */
    suspend fun start(jobId: Long?): StartResult = withContext(dispatcher) {
        queries.transactionWithResult {
            val active = queries.selectActive().executeAsOneOrNull()
            if (active != null) return@transactionWithResult StartResult.AlreadyRunning(active.toModel())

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

    /**
     * Ends the timer and returns the finished entry. Calling it on an entry that
     * has already ended does nothing, so a double tap can't move the end time.
     */
    suspend fun stop(entryId: Long): TimeEntry = withContext(dispatcher) {
        queries.transactionWithResult {
            val entry = requireNotNull(queries.selectById(entryId).executeAsOneOrNull()) { "No entry with id $entryId" }
            if (entry.endedAt == null) {
                // If the device clock moved backwards, end at the start rather than before it.
                val endedAt = maxOf(clock.now().toEpochMilliseconds(), entry.startedAt)
                queries.setEndedAt(endedAt, entryId)
            }
            queries.selectById(entryId).executeAsOne().toModel()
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
        queries.delete(entryId)
    }
}
