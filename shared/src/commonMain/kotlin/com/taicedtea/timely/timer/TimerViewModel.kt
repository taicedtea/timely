package com.taicedtea.timely.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taicedtea.timely.data.ClientRepository
import com.taicedtea.timely.data.JobRepository
import com.taicedtea.timely.data.TimerRepository
import com.taicedtea.timely.model.TimeEntry
import com.taicedtea.timely.time.countingFrom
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
import kotlin.time.Instant

private val FreshStartWindow = kotlin.time.Duration.parse("2s")

enum class TimerStage { Loading, Idle, Running, Paused, Finished }

data class TimerUiState(
    val stage: TimerStage = TimerStage.Loading,
    val clientId: Long? = null,
    val clientName: String = "",
    val jobName: String = "",
    val colorHex: String = "#FAF9F6",
    val clock: String = "00:00:00",
    /**
     * While running, epoch millis when the clock would have read zero (see `countingFrom`), so a
     * native display can compute now − this on its own and stay exact after the app sleeps.
     * Null while idle, paused or on the notes page; then [workedMillis] is the time to show.
     */
    val countingFromEpochMillis: Long? = null,
    val workedMillis: Long = 0,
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

    /**
     * When the user finished holding END. The session isn't ended yet: the notes page shows,
     * SUBMIT ends it at this moment, and going back drops it so the timer carries on as if
     * nothing happened. (If the app is killed on the notes page, the session is still running.)
     */
    private val pendingEnd = MutableStateFlow<PendingEnd?>(null)

    /** When END was held to the top, and the time worked at that moment (frozen on the notes page). */
    private data class PendingEnd(val at: Instant, val worked: Duration)
    private val notes = MutableStateFlow("")

    private val effectChannel = Channel<TimerEffect>(Channel.BUFFERED)
    val effects: Flow<TimerEffect> = effectChannel.receiveAsFlow()

    private data class Heading(val clientId: Long, val clientName: String, val jobName: String, val colorHex: String)

    private val heading: Flow<Heading> = jobRepository.observeJob(jobId).filterNotNull().flatMapLatest { job ->
        clientRepository.observeClient(job.clientId).map { client ->
            Heading(job.clientId, client?.name.orEmpty(), job.name, job.colorHex)
        }
    }

    private val active: Flow<TimeEntry?> = timerRepository.observeActiveEntry()

    private val ownActive: Flow<TimeEntry?> = active.map { entry -> entry?.takeIf { it.jobId == jobId } }

    /** Time on the readout: frozen on the notes page, live while active, zero when idle. */
    private val worked: Flow<Duration> = combine(ownActive, pendingEnd, ::Pair)
        .flatMapLatest { (entry, pending) ->
            when {
                pending != null -> flowOf(pending.worked)
                entry == null -> flowOf(Duration.ZERO)
                else -> clock.workedTicks(entry)
            }
        }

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

    /** Where a running clock counts from; null when it isn't moving (idle, paused, notes page). */
    private val countingFrom: Flow<Instant?> = combine(ownActive, pendingEnd) { entry, pending ->
        if (pending != null) null else entry?.countingFrom(clock.now())
    }

    private val stage: Flow<TimerStage> = combine(ownActive, pendingEnd) { entry, pending ->
        when {
            // Checked first so the notes page stays up while SUBMIT ends the session and closes.
            pending != null -> TimerStage.Finished
            entry == null -> TimerStage.Idle
            entry.isPaused -> TimerStage.Paused
            else -> TimerStage.Running
        }
    }

    val uiState: StateFlow<TimerUiState> = combine(
        combine(heading, stage, worked, ::Triple),
        combine(blockedBy, notes, ::Pair),
        history,
        countingFrom,
    ) { (head, stage, worked), (blocked, notes), history, countingFrom ->
        TimerUiState(
            stage = stage,
            clientId = head.clientId,
            clientName = head.clientName,
            jobName = head.jobName,
            colorHex = head.colorHex,
            clock = worked.toClockParts().format(),
            countingFromEpochMillis = countingFrom?.toEpochMilliseconds(),
            workedMillis = worked.inWholeMilliseconds,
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

    /** The user held END until the red reached the top: show the notes page. */
    fun onHoldComplete() {
        viewModelScope.launch {
            val entry = ownActiveEntry() ?: return@launch
            val now = clock.now()
            pendingEnd.value = PendingEnd(now, entry.duration(now))
        }
    }

    /** Deletes one past session for good (swipe, then tap the trash). */
    fun onDeleteSession(entryId: Long) {
        viewModelScope.launch { timerRepository.deleteEntry(entryId) }
    }

    fun onNotesChange(text: String) { notes.value = text }

    /** Ends the session at the moment the hold finished, saves the notes (blank is fine), and leaves. */
    fun onSubmit() {
        val pending = pendingEnd.value ?: return
        viewModelScope.launch {
            val entry = ownActiveEntry() ?: return@launch
            timerRepository.stop(entry.id, at = pending.at)
            timerRepository.setNotes(entry.id, notes.value)
            effectChannel.send(TimerEffect.Close)
        }
    }

    /** On the notes page, throws the session away (a mistake, say): nothing is saved, and it leaves. */
    fun onDiscard() {
        if (pendingEnd.value == null) return
        viewModelScope.launch {
            val entry = ownActiveEntry() ?: return@launch
            timerRepository.deleteEntry(entry.id)
            effectChannel.send(TimerEffect.Close)
        }
    }

    /**
     * On the notes page, back undoes the end: the timer is still running (or paused) as if END
     * was never held. Anywhere else, back leaves the Timer; a running timer keeps running.
     */
    fun onBack() {
        if (pendingEnd.value != null) {
            pendingEnd.value = null
            notes.value = ""
        } else {
            effectChannel.trySend(TimerEffect.Close)
        }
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
