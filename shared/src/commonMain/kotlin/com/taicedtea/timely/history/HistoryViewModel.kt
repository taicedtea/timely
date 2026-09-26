package com.taicedtea.timely.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taicedtea.timely.data.ClientRepository
import com.taicedtea.timely.data.TimerRepository
import com.taicedtea.timely.model.HistoryEntry
import com.taicedtea.timely.time.duration
import com.taicedtea.timely.time.formatShortDate
import com.taicedtea.timely.time.formatTime
import com.taicedtea.timely.time.formatWorked
import com.taicedtea.timely.time.lengthWithin
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration

data class HistoryUiState(
    val isLoading: Boolean = true,
    /** "All clients", or the client's name. */
    val subtitle: String = "",
    /** The client's color when showing one client; null for all clients (the app palette). */
    val colorHex: String? = null,
    val days: List<HistoryDay> = emptyList(),
)

/** One day: "Mon, Aug 24" with its total, and that day's sessions, newest first. */
data class HistoryDay(val label: String, val total: String, val sessions: List<HistorySession>)

data class HistorySession(
    val id: Long,
    val clientName: String,
    val jobName: String,
    val colorHex: String?,
    val range: String,        // "3:20pm – 5:43pm"
    val worked: String,       // "2h 23m"
    val pauses: List<String>, // "Paused 4:02pm for 12m"
    val notes: String?,
)

// TODO(phase 6): this list is a stand-in until the Calendar exists.
/** Every finished session (or one client's), grouped by the day it started. */
class HistoryViewModel(
    clientId: Long?,
    private val timerRepository: TimerRepository,
    clientRepository: ClientRepository,
) : ViewModel() {

    private val timeZone = TimeZone.currentSystemDefault()

    val uiState: StateFlow<HistoryUiState> = combine(
        timerRepository.observeHistory(clientId),
        if (clientId == null) flowOf(null) else clientRepository.observeClient(clientId),
    ) { history, client ->
        HistoryUiState(
            isLoading = false,
            subtitle = client?.name ?: "All clients",
            colorHex = client?.colorHex,
            days = history
                .groupBy { it.entry.startedAt.toLocalDateTime(timeZone).date }
                .map { (date, entries) ->
                    val total = entries.fold(Duration.ZERO) { sum, it -> sum + it.entry.duration(it.entry.endedAt!!) }
                    HistoryDay(date.formatShortDate(), total.formatWorked(), entries.map { it.toSession() })
                },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    /** Deletes one session for good (swipe, then tap the trash). */
    fun onDeleteSession(entryId: Long) {
        viewModelScope.launch { timerRepository.deleteEntry(entryId) }
    }

    private fun HistoryEntry.toSession(): HistorySession {
        val end = entry.endedAt!!
        return HistorySession(
            id = entry.id,
            clientName = clientName ?: "Quick Timer",
            jobName = jobName ?: "Unassigned",
            colorHex = jobColorHex,
            range = "${entry.startedAt.formatTime(timeZone)} – ${end.formatTime(timeZone)}",
            worked = entry.duration(end).formatWorked(),
            pauses = entry.pauses.map { "Paused ${it.pausedAt.formatTime(timeZone)} for ${it.lengthWithin(entry.startedAt, end).formatWorked()}" },
            notes = entry.notes,
        )
    }
}
