package com.taicedtea.timely.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Instant

/** "08/24/2026 03:20pm", as shown under the client name on Client Detail. */
fun Instant.formatDateTime(timeZone: TimeZone): String =
    toLocalDateTime(timeZone).formatDateTime()

fun LocalDateTime.formatDateTime(): String {
    val hour12 = when (val h = hour % 12) { 0 -> 12; else -> h }
    val amPm = if (hour < 12) "am" else "pm"
    return "${month.number.pad2()}/${day.pad2()}/$year ${hour12.pad2()}:${minute.pad2()}$amPm"
}

private fun Int.pad2() = toString().padStart(2, '0')

/** "3:20pm" */
fun LocalTime.formatTime(): String {
    val hour12 = when (val h = hour % 12) { 0 -> 12; else -> h }
    val amPm = if (hour < 12) "am" else "pm"
    return "$hour12:${minute.pad2()}$amPm"
}

fun Instant.formatTime(timeZone: TimeZone): String = toLocalDateTime(timeZone).time.formatTime()

/** "Mon, Aug 24" */
fun LocalDate.formatShortDate(): String {
    val weekday = dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
    val monthName = month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
    return "$weekday, $monthName $day"
}

/** Compact length for session history: "2h 23m", "45m", "30s". */
fun Duration.formatWorked(): String {
    val totalSeconds = coerceAtLeast(Duration.ZERO).inWholeSeconds
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        minutes > 0 -> "${minutes}m"
        else -> "${totalSeconds}s"
    }
}
