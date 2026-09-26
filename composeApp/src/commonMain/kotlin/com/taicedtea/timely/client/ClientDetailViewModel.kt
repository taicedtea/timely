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
    val colorHex: String = "#629677",
    val dateTime: String = "",
    val jobs: List<JobRow> = emptyList(),
    val addJob: AddJobForm? = null,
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

sealed interface ClientDetailEffect {
    data class OpenTimer(val jobId: Long) : ClientDetailEffect
}

class ClientDetailViewModel(
    private val clientId: Long,
    startAddingJob: Boolean,
    clientRepository: ClientRepository,
    private val jobRepository: JobRepository,
    private val clock: Clock,
) : ViewModel() {

    private val timeZone = TimeZone.currentSystemDefault()
    private val addJobForm = MutableStateFlow(if (startAddingJob) newAddJobForm() else null)
    private val effectChannel = Channel<ClientDetailEffect>(Channel.BUFFERED)
    val effects: Flow<ClientDetailEffect> = effectChannel.receiveAsFlow()

    val uiState: StateFlow<ClientDetailUiState> = combine(
        clientRepository.observeClient(clientId),
        jobRepository.observeJobsWithTotals(clientId),
        clock.ticks(1.minutes),
        addJobForm,
    ) { client, jobs, now, addForm ->
        ClientDetailUiState(
            isLoading = client == null,
            clientName = client?.name.orEmpty(),
            colorHex = client?.colorHex ?: "#629677",
            dateTime = now.formatDateTime(timeZone),
            jobs = jobs.map {
                JobRow(it.job.id, it.job.name, it.job.description, it.job.colorHex, it.total.formatTotal())
            },
            addJob = addForm,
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

    private fun newAddJobForm(): AddJobForm {
        val tone = pastelToneAt(clock.now(), timeZone)
        return AddJobForm(randomPastel(tone), tone)
    }
}
