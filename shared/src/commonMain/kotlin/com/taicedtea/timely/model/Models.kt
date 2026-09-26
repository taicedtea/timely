package com.taicedtea.timely.model

import kotlin.time.Duration
import kotlin.time.Instant

data class Client(
    val id: Long,
    val name: String,
    val colorHex: String,
    val createdAt: Instant,
    val archived: Boolean,
)

data class Job(
    val id: Long,
    val clientId: Long,
    val name: String,
    val description: String?,
    val colorHex: String,
    val createdAt: Instant,
    val archived: Boolean,
)

/**
 * One work session. [endedAt] == null means this is the active timer (running or paused).
 * [jobId] == null means it came from a Quick Timer and hasn't been assigned yet.
 * Time spent in [pauses] doesn't count toward the session's duration.
 */
data class TimeEntry(
    val id: Long,
    val jobId: Long?,
    val startedAt: Instant,
    val endedAt: Instant?,
    val notes: String?,
    val createdAt: Instant,
    val pauses: List<Pause> = emptyList(),
) {
    val isActive: Boolean get() = endedAt == null
    val isPaused: Boolean get() = isActive && pauses.any { it.resumedAt == null }
}

/** A break inside a session. [resumedAt] == null means the session is paused right now. */
data class Pause(
    val id: Long,
    val entryId: Long,
    val pausedAt: Instant,
    val resumedAt: Instant?,
)

/** A job plus its total tracked time (completed entries only). */
data class JobWithTotal(
    val job: Job,
    val total: Duration,
)

/** A job shown in Home's "Recent" list as "Client / Job". */
data class RecentJob(
    val job: Job,
    val client: Client,
    val lastUsedAt: Instant,
)

/** A finished session with the names and colors needed to show it in the history list. */
data class HistoryEntry(
    val entry: TimeEntry,
    val jobName: String?,
    val jobColorHex: String?,
    val clientName: String?,
    val clientColorHex: String?,
)
