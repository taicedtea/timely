package com.taicedtea.timely.time

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class FormattingTest {
    @Test
    fun matchesTheClientDetailFrame() {
        assertEquals("08/24/2026 03:20pm", LocalDateTime(2026, 8, 24, 15, 20).formatDateTime())
    }

    @Test
    fun midnightAndNoonUseTwelve() {
        assertEquals("01/05/2026 12:07am", LocalDateTime(2026, 1, 5, 0, 7).formatDateTime())
        assertEquals("12/31/2026 12:00pm", LocalDateTime(2026, 12, 31, 12, 0).formatDateTime())
    }
}

class HistoryFormattingTest {
    @Test
    fun timesAreShortTwelveHour() {
        assertEquals("3:20pm", kotlinx.datetime.LocalTime(15, 20).formatTime())
        assertEquals("12:05am", kotlinx.datetime.LocalTime(0, 5).formatTime())
    }

    @Test
    fun datesShowWeekdayAndMonth() {
        assertEquals("Mon, Aug 24", kotlinx.datetime.LocalDate(2026, 8, 24).formatShortDate())
    }

    @Test
    fun workedIsCompact() {
        assertEquals("2h 23m", (143 * 60).toSeconds().formatWorked())
        assertEquals("2h", (120 * 60).toSeconds().formatWorked())
        assertEquals("45m", (45 * 60 + 10).toSeconds().formatWorked())
        assertEquals("30s", 30.toSeconds().formatWorked())
    }

    private fun Int.toSeconds() = kotlin.time.Duration.parse("${this}s")
}
