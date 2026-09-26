package com.taicedtea.timely.client

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taicedtea.timely.color.PastelTone
import com.taicedtea.timely.color.pastelToneAt
import com.taicedtea.timely.color.randomPastel
import com.taicedtea.timely.data.ClientRepository
import com.taicedtea.timely.data.JobRepository
import com.taicedtea.timely.time.formatDateTime
import com.taicedtea.timely.time.formatTotal
import com.taicedtea.timely.time.ticks
import com.taicedtea.timely.presentation.ConfirmDelete
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

data class ClientDetailUiState(
    val isLoading: Boolean = true,
    val clientName: String = "",
    val colorHex: String = "#FAF9F6",
    val dateTime: String = "",
    val jobs: List<JobRow> = emptyList(),
    val addJob: AddJobForm? = null,
    val edit: EditClientForm? = null,
    val confirmDelete: ConfirmDelete? = null,
)

data class JobRow(
    val id: Long,
    val name: String,
    val description: String?,
    val colorHex: String,
    val total: String,
)

/** The Add Job sheet is open, with a random color already picked for the time of day. */
data class AddJobForm(val suggestedColor: String, val tone: PastelTone)

/** The Edit sheet is open for this client. */
data class EditClientForm(val name: String, val colorHex: String, val suggestedColor: String, val tone: PastelTone)

sealed interface ClientDetailEffect {
    data class OpenTimer(val jobId: Long) : ClientDetailEffect
    data object Close : ClientDetailEffect
}

/** What a confirmed delete will remove. */
private sealed interface PendingDelete {
    data class Job(val id: Long) : PendingDelete
    data object Client : PendingDelete
}

class ClientDetailViewModel(
    private val clientId: Long,
    startAddingJob: Boolean,
    private val clientRepository: ClientRepository,
    private val jobRepository: JobRepository,
    private val clock: Clock,
) : ViewModel() {

    private val timeZone = TimeZone.currentSystemDefault()
    private val addJobForm = MutableStateFlow(if (startAddingJob) newAddJobForm() else null)
    private val editForm = MutableStateFlow<EditClientForm?>(null)
    private val pendingDelete = MutableStateFlow<Pair<PendingDelete, ConfirmDelete>?>(null)
    private val effectChannel = Channel<ClientDetailEffect>(Channel.BUFFERED)
    val effects: Flow<ClientDetailEffect> = effectChannel.receiveAsFlow()

    private val sheets = combine(addJobForm, editForm, pendingDelete, ::Triple)

    val uiState: StateFlow<ClientDetailUiState> = combine(
        clientRepository.observeClient(clientId),
        jobRepository.observeJobsWithTotals(clientId),
        clock.ticks(1.minutes),
        sheets,
    ) { client, jobs, now, (addForm, edit, delete) ->
        ClientDetailUiState(
            isLoading = client == null,
            clientName = client?.name.orEmpty(),
            colorHex = client?.colorHex ?: "#FAF9F6",
            dateTime = now.formatDateTime(timeZone),
            jobs = jobs.map {
                JobRow(it.job.id, it.job.name, it.job.description, it.job.colorHex, it.total.formatTotal())
            },
            addJob = addForm,
            edit = edit,
            confirmDelete = delete?.second,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClientDetailUiState())

    fun onAddJobClick() { addJobForm.value = newAddJobForm() }

    fun onAddJobDismiss() { addJobForm.value = null }

    /** Creates the job, then opens its Timer (New Job → Timer). */
    fun onCreateJob(name: String, description: String, colorHex: String) {
        viewModelScope.launch {
            val job = jobRepository.addJob(clientId, name, description, colorHex)
            addJobForm.value = null
            effectChannel.send(ClientDetailEffect.OpenTimer(job.id))
        }
    }

    fun onJobClick(jobId: Long) {
        effectChannel.trySend(ClientDetailEffect.OpenTimer(jobId))
    }

    fun onEditClick() {
        val state = uiState.value
        val tone = pastelToneAt(clock.now(), timeZone)
        editForm.value = EditClientForm(state.clientName, state.colorHex, randomPastel(tone), tone)
    }

    fun onEditDismiss() { editForm.value = null }

    fun onSaveClient(name: String, colorHex: String) {
        viewModelScope.launch {
            clientRepository.updateClient(clientId, name, colorHex)
            editForm.value = null
        }
    }

    fun onDeleteJobRequest(jobId: Long) {
        val job = uiState.value.jobs.firstOrNull { it.id == jobId } ?: return
        pendingDelete.value = PendingDelete.Job(jobId) to ConfirmDelete(
            title = "Delete ${job.name}?",
            message = "This deletes the job and all ${job.total} of its sessions and notes. It can't be undone.",
        )
    }

    fun onDeleteClientRequest() {
        val name = uiState.value.clientName
        pendingDelete.value = PendingDelete.Client to ConfirmDelete(
            title = "Delete $name?",
            message = "This deletes $name, every job, and all of their sessions and notes. It can't be undone.",
        )
    }

    fun onConfirmDelete() {
        val (target, _) = pendingDelete.value ?: return
        pendingDelete.value = null
        viewModelScope.launch {
            when (target) {
                is PendingDelete.Job -> jobRepository.deleteJob(target.id)
                PendingDelete.Client -> {
                    editForm.value = null
                    clientRepository.deleteClient(clientId)
                    effectChannel.send(ClientDetailEffect.Close)
                }
            }
        }
    }

    fun onCancelDelete() { pendingDelete.value = null }

    private fun newAddJobForm(): AddJobForm {
        val tone = pastelToneAt(clock.now(), timeZone)
        return AddJobForm(randomPastel(tone), tone)
    }
}
