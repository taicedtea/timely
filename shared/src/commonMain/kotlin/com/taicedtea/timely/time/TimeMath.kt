package com.taicedtea.timely.time

import com.taicedtea.timely.model.Pause
import com.taicedtea.timely.model.TimeEntry
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.ZERO
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * All of Timely's time math lives here. Nothing in the app stores a duration or a total;
 * everything is computed from an entry's startedAt/endedAt.
 */

/** Time on the clock for a timer that started at [startedAt]. Never negative, even if the device clock jumps back. */
fun elapsed(startedAt: Instant, now: Instant): Duration =
    (now - startedAt).coerceAtLeast(ZERO)

/**
 * Time actually worked in an entry: start to end (or [now] if it's still going),
 * minus its pauses. A paused entry stops growing.
 */
fun TimeEntry.duration(now: Instant): Duration {
    val end = endedAt ?: now
    return (elapsed(startedAt, end) - pausedTime(now)).coerceAtLeast(ZERO)
}

/** Total time spent paused, counting an open pause up to [now]. Pauses are clipped to the entry's own span. */
fun TimeEntry.pausedTime(now: Instant): Duration {
    val end = endedAt ?: now
    return pauses.fold(ZERO) { sum, pause -> sum + pause.lengthWithin(startedAt, end) }
}

/** How long one pause lasted, clipped to [from, until]. An open pause runs until [until]. */
fun Pause.lengthWithin(from: Instant, until: Instant): Duration {
    val start = maxOf(pausedAt, from)
    val end = minOf(resumedAt ?: until, until)
    return elapsed(start, end)
}

/**
 * For a running entry, the moment its clock would read 00:00:00 if it had never paused
 * (startedAt pushed later by every finished pause). Time worked is then just now minus this,
 * so a display can tick on its own (e.g. SwiftUI, a Live Activity) without a counter.
 * Null when the entry is paused or finished, since its time isn't moving.
 */
fun TimeEntry.countingFrom(now: Instant): Instant? =
    if (!isActive || isPaused) null else startedAt + pausedTime(now)

/** Sum of all completed entries. Active entries are left out, since their length isn't final yet. */
fun totalOf(entries: List<TimeEntry>): Duration =
    entries.filter { !it.isActive }
        .fold(ZERO) { sum, entry -> sum + entry.duration(entry.endedAt!!) }

/** Completed time per job. Unassigned (Quick Timer) entries are skipped. */
fun totalsByJob(entries: List<TimeEntry>): Map<Long, Duration> =
    entries.filter { it.jobId != null }
        .groupBy { it.jobId!! }
        .mapValues { (_, jobEntries) -> totalOf(jobEntries) }

/** Entries grouped by the local calendar day they started on. */
fun entriesByDay(entries: List<TimeEntry>, timeZone: TimeZone): Map<LocalDate, List<TimeEntry>> =
    entries.groupBy { it.startedAt.toLocalDateTime(timeZone).date }

/** The pieces of a clock readout, e.g. 02 : 23 : 46. */
data class ClockParts(val hours: Long, val minutes: Int, val seconds: Int) {
    /** "02:23:46". Hours grow past two digits instead of wrapping ("123:04:05"). */
    fun format(): String =
        "${hours.toString().padStart(2, '0')}:${minutes.pad2()}:${seconds.pad2()}"

    private fun Int.pad2() = toString().padStart(2, '0')
}

fun Duration.toClockParts(): ClockParts {
    val totalSeconds = coerceAtLeast(ZERO).inWholeSeconds
    return ClockParts(
        hours = totalSeconds / 3600,
        minutes = ((totalSeconds % 3600) / 60).toInt(),
        seconds = (totalSeconds % 60).toInt(),
    )
}

/**
 * Short total for job cards: "45 min" under an hour, otherwise hours to one decimal
 * with a trailing ".0" dropped ("12 hrs", "12.5 hrs", "1 hr").
 */
fun Duration.formatTotal(): String {
    if (this < 1.hours) return "${inWholeMinutes} min"
    val tenths = (this / 1.hours * 10).roundToLong()
    val whole = tenths / 10
    val fraction = tenths % 10
    val number = if (fraction == 0L) "$whole" else "$whole.$fraction"
    return if (tenths == 10L) "1 hr" else "$number hrs"
}
