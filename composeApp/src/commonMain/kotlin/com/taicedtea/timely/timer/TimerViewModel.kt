package com.taicedtea.timely.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taicedtea.timely.data.ClientRepository
import com.taicedtea.timely.data.JobRepository
import com.taicedtea.timely.data.TimerRepository
import com.taicedtea.timely.model.TimeEntry
import com.taicedtea.timely.time.duration
import com.taicedtea.timely.time.formatShortDate
import com.taicedtea.timely.time.formatTime
import com.taicedtea.timely.time.formatWorked
import com.taicedtea.timely.time.lengthWithin
import com.taicedtea.timely.time.toClockParts
import com.taicedtea.timely.time.workedTicks
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration

private val FreshStartWindow = kotlin.time.Duration.parse("2s")

enum class TimerStage { Loading, Idle, Running, Paused, Finished }

data class TimerUiState(
    val stage: TimerStage = TimerStage.Loading,
    val clientName: String = "",
    val jobName: String = "",
    val colorHex: String = "#629677",
    val clock: String = "00:00:00",
    val isHoldSheetOpen: Boolean = false,
    /** Another job's session is active, so this one can't start. */
    val blockedBy: BlockedBy? = null,
    val notes: String = "",
    val history: List<SessionItem> = emptyList(),
    /** Started within the last moment (e.g. from Home's panel), so the circle should still grow in. */
    val isFreshStart: Boolean = false,
) {
    /** The END bar shows while this job's session is active. */
    val isActive: Boolean get() = stage == TimerStage.Running || stage == TimerStage.Paused
}

data class BlockedBy(val label: String, val isPaused: Boolean, val jobId: Long?)

/** One past session in the history list. */
data class SessionItem(
    val id: Long,
    val date: String,          // "Mon, Aug 24"
    val range: String,         // "3:20pm – 5:43pm"
    val worked: String,        // "2h 23m"
    val pauses: List<String>,  // "Paused 4:02pm for 12m"
    val notes: String?,
)

sealed interface TimerEffect {
    data object Close : TimerEffect
    data class OpenTimer(val jobId: Long) : TimerEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModel(
    private val jobId: Long,
    jobRepository: JobRepository,
    clientRepository: ClientRepository,
    private val timerRepository: TimerRepository,
    private val clock: Clock,
) : ViewModel() {

    private val timeZone = TimeZone.currentSystemDefault()

    /** The session that was just ended here, kept until its notes are submitted or skipped. */
    private val finished = MutableStateFlow<TimeEntry?>(null)
    private val isHoldSheetOpen = MutableStateFlow(false)
    private val notes = MutableStateFlow("")

    private val effectChannel = Channel<TimerEffect>(Channel.BUFFERED)
    val effects: Flow<TimerEffect> = effectChannel.receiveAsFlow()

    private data class Heading(val clientName: String, val jobName: String, val colorHex: String)

    private val heading: Flow<Heading> = jobRepository.observeJob(jobId).filterNotNull().flatMapLatest { job ->
        clientRepository.observeClient(job.clientId).map { client ->
            Heading(client?.name.orEmpty(), job.name, job.colorHex)
        }
    }

    private val active: Flow<TimeEntry?> = timerRepository.observeActiveEntry()

    /** Time on the readout: the finished session, this job's live session, or zero. */
    private val worked: Flow<Duration> = combine(active, finished) { entry, done -> done ?: entry?.takeIf { it.jobId == jobId } }
        .flatMapLatest { entry -> if (entry == null) flowOf(Duration.ZERO) else clock.workedTicks(entry) }

    private val blockedBy: Flow<BlockedBy?> = active.flatMapLatest { entry ->
        when {
            entry == null || entry.jobId == jobId -> flowOf(null)
            entry.jobId == null -> flowOf(BlockedBy("Quick Timer", entry.isPaused, null))
            else -> jobRepository.observeJob(entry.jobId!!).filterNotNull().flatMapLatest { job ->
                clientRepository.observeClient(job.clientId).map { client ->
                    BlockedBy("${client?.name.orEmpty()} / ${job.name}", entry.isPaused, job.id)
                }
            }
        }
    }

    private val history: Flow<List<SessionItem>> = timerRepository.observeEntriesForJob(jobId).map { entries ->
        entries.filter { !it.isActive }.map { it.toSessionItem() }
    }

    private val stage: Flow<TimerStage> = combine(active, finished) { entry, done ->
        when {
            done != null -> TimerStage.Finished
            entry?.jobId == jobId && entry.isPaused -> TimerStage.Paused
            entry?.jobId == jobId -> TimerStage.Running
            else -> TimerStage.Idle
        }
    }

    val uiState: StateFlow<TimerUiState> = combine(
        combine(heading, stage, worked, ::Triple),
        combine(isHoldSheetOpen, blockedBy, notes, ::Triple),
        history,
    ) { (head, stage, worked), (holdOpen, blocked, notes), history ->
        TimerUiState(
            stage = stage,
            clientName = head.clientName,
            jobName = head.jobName,
            colorHex = head.colorHex,
            clock = worked.toClockParts().format(),
            isHoldSheetOpen = holdOpen && (stage == TimerStage.Running || stage == TimerStage.Paused),
            blockedBy = blocked,
            notes = notes,
            history = history,
            isFreshStart = stage == TimerStage.Running && worked < FreshStartWindow,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimerUiState())

    /** The circle: start when idle, pause when running, resume when paused. */
    fun onCircleTap() {
        val state = uiState.value
        viewModelScope.launch {
            when (state.stage) {
                TimerStage.Idle -> {
                    val blocked = state.blockedBy
                    if (blocked != null) {
                        blocked.jobId?.let { effectChannel.send(TimerEffect.OpenTimer(it)) }
                    } else {
                        timerRepository.start(jobId)
                    }
                }
                TimerStage.Running -> ownActiveEntry()?.let { timerRepository.pause(it.id) }
                TimerStage.Paused -> ownActiveEntry()?.let { timerRepository.resume(it.id) }
                TimerStage.Loading, TimerStage.Finished -> Unit
            }
        }
    }

    fun onBlockedClick() {
        uiState.value.blockedBy?.jobId?.let { effectChannel.trySend(TimerEffect.OpenTimer(it)) }
    }

    fun onEndClick() { isHoldSheetOpen.value = true }

    fun onHoldCancel() { isHoldSheetOpen.value = false }

    /** The user held long enough: end the session and show the notes prompt. */
    fun onHoldComplete() {
        viewModelScope.launch {
            val entry = ownActiveEntry() ?: return@launch
            finished.value = timerRepository.stop(entry.id)
            isHoldSheetOpen.value = false
        }
    }

    fun onNotesChange(text: String) { notes.value = text }

    /** Saves the notes (blank is fine, the prompt is optional) and leaves the Timer. */
    fun onSubmit() {
        val entry = finished.value ?: return
        viewModelScope.launch {
            timerRepository.setNotes(entry.id, notes.value)
            effectChannel.send(TimerEffect.Close)
        }
    }

    /** Back closes the hold sheet first; otherwise it leaves (a running timer keeps running). */
    fun onBack() {
        if (isHoldSheetOpen.value) isHoldSheetOpen.value = false
        else effectChannel.trySend(TimerEffect.Close)
    }

    private suspend fun ownActiveEntry(): TimeEntry? =
        timerRepository.getActiveEntry()?.takeIf { it.jobId == jobId }

    private fun TimeEntry.toSessionItem(): SessionItem {
        val end = endedAt!!
        return SessionItem(
            id = id,
            date = startedAt.toLocalDateTime(timeZone).date.formatShortDate(),
            range = "${startedAt.formatTime(timeZone)} – ${end.formatTime(timeZone)}",
            worked = duration(end).formatWorked(),
            pauses = pauses.map { pause ->
                "Paused ${pause.pausedAt.formatTime(timeZone)} for ${pause.lengthWithin(startedAt, end).formatWorked()}"
            },
            notes = notes,
        )
    }
}
