package com.taicedtea.timely.session

import com.taicedtea.timely.color.PaperHex
import com.taicedtea.timely.color.surfaceTones
import com.taicedtea.timely.data.ClientRepository
import com.taicedtea.timely.data.JobRepository
import com.taicedtea.timely.data.StartResult
import com.taicedtea.timely.data.TimerRepository
import com.taicedtea.timely.model.TimeEntry
import com.taicedtea.timely.time.countingFrom
import com.taicedtea.timely.time.duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/**
 * What the system surfaces outside the app (Live Activity, Dynamic Island, widgets) need to
 * show: the session that's going, if any, and otherwise the last job to resume. Everything is
 * timestamps, never a counter, so those surfaces can tick on their own while the app sleeps.
 */
data class LiveSnapshot(
    val active: LiveSession?,
    val lastJob: LiveJob?,
)

data class LiveSession(
    val entryId: Long,
    /** Null for a Quick Timer that hasn't been assigned yet. */
    val jobId: Long?,
    val clientName: String,
    val jobName: String?,
    val colors: LiveColors,
    val startedAtEpochMillis: Long,
    /** When the clock would have read zero; null while paused. */
    val countingFromEpochMillis: Long?,
    /** Time worked so far; what to show while paused. */
    val workedMillis: Long,
    val isPaused: Boolean,
)

data class LiveJob(
    val jobId: Long,
    val clientName: String,
    val jobName: String,
    val colors: LiveColors,
)

/** Precomputed colors, since the widget extension can't run the shared color rules itself. */
data class LiveColors(
    val backgroundHex: String,
    /** Ink or paper, whichever reads on the background. */
    val textHex: String,
    val mutedAlpha: Float,
    val isLight: Boolean,
) {
    companion object {
        fun of(hex: String): LiveColors {
            val tones = surfaceTones(hex)
            return LiveColors(tones.background.toHex(), tones.text.toHex(), tones.mutedAlpha, tones.isLight)
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class LiveSessions(
    private val clientRepository: ClientRepository,
    private val jobRepository: JobRepository,
    private val timerRepository: TimerRepository,
    private val clock: Clock,
) {
    /** Re-emits whenever the session starts, pauses, resumes, ends, or its names or colors change. */
    fun observe(): Flow<LiveSnapshot> = combine(
        timerRepository.observeActiveEntry().flatMapLatest { entry ->
            if (entry == null) flowOf(null) else observeSession(entry)
        },
        jobRepository.observeRecentJobs(limit = 1).map { recent ->
            recent.firstOrNull()?.let { LiveJob(it.job.id, it.client.name, it.job.name, LiveColors.of(it.job.colorHex)) }
        },
    ) { active, lastJob -> LiveSnapshot(active, lastJob) }
        .distinctUntilChanged()

    /**
     * "Resume" from a widget: starts the last job (or finds the session already going) and returns
     * the job whose Timer to open. Null when there's nothing to resume (or it's an unassigned Quick Timer).
     */
    suspend fun resumeLastJob(): Long? = when (val result = timerRepository.resumeLastJob()) {
        is StartResult.Started -> result.entry.jobId
        is StartResult.AlreadyRunning -> result.active.jobId
        StartResult.NoLastJob -> null
    }

    private fun observeSession(entry: TimeEntry): Flow<LiveSession> {
        val names: Flow<Triple<String, String?, String>> = when (val jobId = entry.jobId) {
            null -> flowOf(Triple("Quick Timer", null, PaperHex))
            else -> jobRepository.observeJob(jobId).flatMapLatest { job ->
                if (job == null) flowOf(Triple("", null, PaperHex))
                else clientRepository.observeClient(job.clientId).map { Triple(it?.name.orEmpty(), job.name, job.colorHex) }
            }
        }
        return names.map { (client, job, colorHex) ->
            val now = clock.now()
            LiveSession(
                entryId = entry.id,
                jobId = entry.jobId,
                clientName = client,
                jobName = job,
                colors = LiveColors.of(colorHex),
                startedAtEpochMillis = entry.startedAt.toEpochMilliseconds(),
                countingFromEpochMillis = entry.countingFrom(now)?.toEpochMilliseconds(),
                workedMillis = entry.duration(now).inWholeMilliseconds,
                isPaused = entry.isPaused,
            )
        }
    }
}
