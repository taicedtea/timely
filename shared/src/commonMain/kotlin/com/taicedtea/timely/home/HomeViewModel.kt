package com.taicedtea.timely.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taicedtea.timely.color.PastelTone
import com.taicedtea.timely.color.pastelToneAt
import com.taicedtea.timely.color.randomPastel
import com.taicedtea.timely.data.ClientRepository
import com.taicedtea.timely.data.JobRepository
import com.taicedtea.timely.data.StartResult
import com.taicedtea.timely.data.TimerRepository
import com.taicedtea.timely.time.toClockParts
import com.taicedtea.timely.presentation.ConfirmDelete
import com.taicedtea.timely.time.workedTicks
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

data class HomeUiState(
    val isLoading: Boolean = true,
    val recent: List<RecentItem> = emptyList(),
    val clients: List<ClientItem> = emptyList(),
    val addClient: AddClientForm? = null,
    val panel: PanelState = PanelState(),
    val confirmDelete: ConfirmDelete? = null,
) {
    val hasRecent: Boolean get() = recent.isNotEmpty()
    val hasClients: Boolean get() = clients.isNotEmpty()
}

/**
 * The bottom panel. With a session going, it shows that session live; otherwise it offers
 * to resume the last job, or is disabled ("start last job") when nothing has been timed yet.
 */
data class PanelState(
    /** Leading words, e.g. "Resume" or "Paused". Shown bold with the client. */
    val action: String = "start last job",
    val clientName: String? = null,
    val jobName: String? = null,
    /** The job's color; null when there's no job yet (the panel uses the app palette). */
    val colorHex: String? = null,
    val time: String = "00:00:00",
    val isLive: Boolean = false,
    val isEnabled: Boolean = false,
)

/** The Add Client sheet is open, with a random color already picked for the time of day. */
data class AddClientForm(val suggestedColor: String, val tone: PastelTone)

data class RecentItem(val jobId: Long, val clientName: String, val jobName: String, val colorHex: String)

data class ClientItem(val id: Long, val name: String, val colorHex: String)

/** One-off navigation requests from Home. */
sealed interface HomeEffect {
    data class OpenClient(val clientId: Long, val startAddingJob: Boolean = false) : HomeEffect
    data class OpenTimer(val jobId: Long) : HomeEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val clientRepository: ClientRepository,
    private val jobRepository: JobRepository,
    private val timerRepository: TimerRepository,
    private val clock: Clock,
) : ViewModel() {

    private val addClientForm = MutableStateFlow<AddClientForm?>(null)
    /** A client waiting on "Delete?" confirmation. */
    private val pendingDelete = MutableStateFlow<Pair<Long, ConfirmDelete>?>(null)
    private val effectChannel = Channel<HomeEffect>(Channel.BUFFERED)
    val effects: Flow<HomeEffect> = effectChannel.receiveAsFlow()

    private val recentJobs = jobRepository.observeRecentJobs(limit = RECENT_ON_HOME)

    /** The active session (if any) with its live time and "Client / Job" label. */
    private val live: Flow<PanelState?> = timerRepository.observeActiveEntry().flatMapLatest { entry ->
        if (entry == null) return@flatMapLatest flowOf(null)
        val names: Flow<Triple<String, String?, String?>> = when (val jobId = entry.jobId) {
            null -> flowOf(Triple("Quick Timer", null, null))
            else -> jobRepository.observeJob(jobId).flatMapLatest { job ->
                if (job == null) flowOf(Triple("", null, null))
                else clientRepository.observeClient(job.clientId).map { Triple(it?.name.orEmpty(), job.name, job.colorHex) }
            }
        }
        combine(names, clock.workedTicks(entry)) { (client, job, color), worked ->
            PanelState(
                action = if (entry.isPaused) "Paused" else "",
                clientName = client,
                jobName = job,
                colorHex = color,
                time = worked.toClockParts().format(),
                isLive = !entry.isPaused,
                isEnabled = true,
            )
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        clientRepository.observeClients(),
        recentJobs,
        combine(addClientForm, pendingDelete, ::Pair),
        live,
    ) { clients, recent, (addForm, delete), livePanel ->
        HomeUiState(
            isLoading = false,
            recent = recent.map { RecentItem(it.job.id, it.client.name, it.job.name, it.job.colorHex) },
            clients = clients.map { ClientItem(it.id, it.name, it.colorHex) },
            addClient = addForm,
            panel = livePanel ?: recent.firstOrNull()?.let {
                PanelState(action = "Resume", clientName = it.client.name, jobName = it.job.name, colorHex = it.job.colorHex, isEnabled = true)
            } ?: PanelState(),
            confirmDelete = delete?.second,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /**
     * One tap: with a session going, open it; otherwise start the last job right away (so the
     * time counts from this tap) and open its Timer.
     */
    fun onPanelClick() {
        viewModelScope.launch {
            when (val result = timerRepository.resumeLastJob()) {
                is StartResult.Started -> result.entry.jobId?.let { effectChannel.send(HomeEffect.OpenTimer(it)) }
                is StartResult.AlreadyRunning -> result.active.jobId?.let { effectChannel.send(HomeEffect.OpenTimer(it)) }
                // TODO(phase 5): an active Quick Timer (no job) opens the Quick Timer screen.
                StartResult.NoLastJob -> Unit
            }
        }
    }

    fun onAddClientClick() {
        val tone = pastelToneAt(clock.now(), TimeZone.currentSystemDefault())
        addClientForm.value = AddClientForm(randomPastel(tone), tone)
    }

    fun onAddClientDismiss() { addClientForm.value = null }

    /** Creates the client, then goes straight to its screen to add the first job (New Client → New Job). */
    fun onCreateClient(name: String, colorHex: String) {
        viewModelScope.launch {
            val client = clientRepository.addClient(name, colorHex)
            addClientForm.value = null
            effectChannel.send(HomeEffect.OpenClient(client.id, startAddingJob = true))
        }
    }

    fun onClientClick(clientId: Long) {
        effectChannel.trySend(HomeEffect.OpenClient(clientId))
    }

    fun onDeleteClientRequest(clientId: Long) {
        val name = uiState.value.clients.firstOrNull { it.id == clientId }?.name ?: return
        pendingDelete.value = clientId to ConfirmDelete(
            title = "Delete $name?",
            message = "This deletes $name, every job, and all of their sessions and notes. It can't be undone.",
        )
    }

    fun onConfirmDelete() {
        val (clientId, _) = pendingDelete.value ?: return
        pendingDelete.value = null
        viewModelScope.launch { clientRepository.deleteClient(clientId) }
    }

    fun onCancelDelete() { pendingDelete.value = null }

    /** Swiped out of Recent. The job and its history stay; it returns once it's timed again. */
    fun onRemoveFromRecent(jobId: Long) {
        viewModelScope.launch { jobRepository.hideFromRecent(jobId) }
    }

    fun onRecentClick(jobId: Long) {
        effectChannel.trySend(HomeEffect.OpenTimer(jobId))
    }
}

/** Recent scrolls, three at a time, through the last ten jobs. */
private const val RECENT_ON_HOME = 10
