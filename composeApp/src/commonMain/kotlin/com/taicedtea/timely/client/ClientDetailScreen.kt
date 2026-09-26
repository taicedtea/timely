package com.taicedtea.timely.client

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taicedtea.timely.theme.Spacing
import com.taicedtea.timely.theme.SurfaceColors
import com.taicedtea.timely.theme.TimelyTheme
import com.taicedtea.timely.theme.bandColors
import com.taicedtea.timely.theme.surfaceColors
import com.taicedtea.timely.ui.BackButton
import com.taicedtea.timely.ui.CalendarIcon
import com.taicedtea.timely.ui.ClockIcon
import com.taicedtea.timely.ui.PlusIcon
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ClientDetailScreen(
    clientId: Long,
    startAddingJob: Boolean,
    onOpenTimer: (jobId: Long) -> Unit,
    onBack: () -> Unit,
    viewModel: ClientDetailViewModel = koinViewModel(key = "client-$clientId") { parametersOf(clientId, startAddingJob) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ClientDetailEffect.OpenTimer -> onOpenTimer(effect.jobId)
            }
        }
    }

    val colors = surfaceColors(state.colorHex)
    Box(Modifier.fillMaxSize().background(colors.background)) {
        if (!state.isLoading) {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.rowGap),
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            ) {
                item { ClientHeader(state.clientName, state.dateTime, colors) }
                item { JobsHeader(colors, onAddClick = viewModel::onAddJobClick) }
                if (state.jobs.isEmpty()) {
                    item {
                        Text(
                            text = "Add your first job!",
                            style = TimelyTheme.type.listMedium,
                            color = colors.text,
                            modifier = Modifier.padding(horizontal = Spacing.detailEdge),
                        )
                    }
                }
                items(state.jobs, key = { it.id }) { job ->
                    JobRowItem(job, onClick = { viewModel.onJobClick(job.id) })
                }
            }
        }
        BackButton(colors.title, onClick = onBack, modifier = Modifier.statusBarsPadding().padding(start = 8.dp, top = 8.dp))
    }

    state.addJob?.let { form ->
        AddJobSheet(
            suggestedColor = form.suggestedColor,
            tone = form.tone,
            onDismiss = viewModel::onAddJobDismiss,
            onCreate = viewModel::onCreateJob,
        )
    }
}

/** Client name, current date/time, and the calendar shortcut. */
@Composable
private fun ClientHeader(name: String, dateTime: String, colors: SurfaceColors) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.detailEdge)) {
        Text(
            text = name,
            style = TimelyTheme.type.display,
            color = colors.title,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ClockIcon(colors.title)
            Spacer(Modifier.width(8.dp))
            Text(dateTime, style = TimelyTheme.type.meta, color = colors.title, modifier = Modifier.weight(1f))
            // TODO(phase 6): open this client's Calendar.
            CalendarIcon(colors.title)
        }
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun JobsHeader(colors: SurfaceColors, onAddClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = Spacing.detailEdge, end = 20.dp),
    ) {
        Text("Jobs", style = TimelyTheme.type.header, color = colors.muted, modifier = Modifier.weight(1f))
        Box(Modifier.clickable(onClick = onAddClick).padding(8.dp)) {
            PlusIcon(colors.text)
        }
    }
}

/** Full-width job band in the job's color: name and total on top, description below. */
@Composable
private fun JobRowItem(job: JobRow, onClick: () -> Unit) {
    val colors = bandColors(job.colorHex)
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.background)
            .clickable(onClick = onClick)
            .padding(start = Spacing.detailEdge, end = 36.dp, top = 22.dp, bottom = 30.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = job.name,
                style = TimelyTheme.type.jobTitle,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            Text(job.total, style = TimelyTheme.type.stat, color = colors.muted)
        }
        job.description?.let {
            Spacer(Modifier.height(14.dp))
            Text(it, style = TimelyTheme.type.body, color = colors.muted)
        }
    }
}
