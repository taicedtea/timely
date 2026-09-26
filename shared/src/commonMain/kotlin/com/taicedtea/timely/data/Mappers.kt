package com.taicedtea.timely.data

import com.taicedtea.timely.model.Client
import com.taicedtea.timely.model.Job
import com.taicedtea.timely.model.TimeEntry
import kotlin.time.Instant
import com.taicedtea.timely.db.Client as ClientRow
import com.taicedtea.timely.db.Job as JobRow
import com.taicedtea.timely.db.TimeEntry as TimeEntryRow

// Database rows use epoch millis and 0/1 flags; the rest of the app uses Instants and Booleans.

internal fun Long.toInstant(): Instant = Instant.fromEpochMilliseconds(this)
internal fun Boolean.toFlag(): Long = if (this) 1L else 0L

internal fun ClientRow.toModel() = Client(
    id = id,
    name = name,
    colorHex = colorHex,
    createdAt = createdAt.toInstant(),
    archived = archived == 1L,
)

internal fun JobRow.toModel() = Job(
    id = id,
    clientId = clientId,
    name = name,
    description = description,
    createdAt = createdAt.toInstant(),
    archived = archived == 1L,
)

internal fun TimeEntryRow.toModel() = TimeEntry(
    id = id,
    jobId = jobId,
    startedAt = startedAt.toInstant(),
    endedAt = endedAt?.toInstant(),
    notes = notes,
    createdAt = createdAt.toInstant(),
)

/** Trims text input; blank becomes null so "no notes" is always stored the same way. */
internal fun String?.cleaned(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
