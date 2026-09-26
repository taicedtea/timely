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
    val createdAt: Instant,
    val archived: Boolean,
)

/**
 * One stretch of tracked time. [endedAt] == null means this is the running timer.
 * [jobId] == null means it came from a Quick Timer and hasn't been assigned yet.
 */
data class TimeEntry(
    val id: Long,
    val jobId: Long?,
    val startedAt: Instant,
    val endedAt: Instant?,
    val notes: String?,
    val createdAt: Instant,
) {
    val isActive: Boolean get() = endedAt == null
}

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
