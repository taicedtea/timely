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
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taicedtea.timely.theme.Spacing
import com.taicedtea.timely.theme.SurfaceColors
import com.taicedtea.timely.theme.TimelyTheme
import com.taicedtea.timely.theme.ribbonColorsOn
import com.taicedtea.timely.theme.surfaceColors
import com.taicedtea.timely.ui.BackButton
import com.taicedtea.timely.ui.ConfirmDeleteDialog
import com.taicedtea.timely.ui.NameAndColorSheet
import com.taicedtea.timely.ui.SwipeableRibbon
import com.taicedtea.timely.ui.CalendarIcon
import com.taicedtea.timely.ui.ClockIcon
import com.taicedtea.timely.ui.PlusIcon
import com.taicedtea.timely.ui.StatusBarIcons
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ClientDetailScreen(
    clientId: Long,
    startAddingJob: Boolean,
    onOpenTimer: (jobId: Long) -> Unit,
    onOpenHistory: () -> Unit,
    onBack: () -> Unit,
    viewModel: ClientDetailViewModel = koinViewModel(key = "client-$clientId") { parametersOf(clientId, startAddingJob) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ClientDetailEffect.OpenTimer -> onOpenTimer(effect.jobId)
                ClientDetailEffect.Close -> onBack()
            }
        }
    }

    val colors = surfaceColors(state.colorHex)
    StatusBarIcons(dark = colors.isLight)
    Box(Modifier.fillMaxSize().background(colors.background)) {
        if (!state.isLoading) {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.rowGap),
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            ) {
                item { ClientHeader(state.clientName, state.dateTime, colors, onOpenHistory) }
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
                    JobRibbon(
                        job = job,
                        screenHex = state.colorHex,
                        onClick = { viewModel.onJobClick(job.id) },
                        onDelete = { viewModel.onDeleteJobRequest(job.id) },
                    )
                }
            }
        }
        BackButton(colors.title, onClick = onBack, modifier = Modifier.statusBarsPadding().padding(start = 8.dp, top = 8.dp))
        // TODO(design): Edit control. No frame yet.
        Text(
            "Edit",
            style = TimelyTheme.type.meta,
            color = colors.title,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(end = 12.dp, top = 8.dp)
                .clickable(onClick = viewModel::onEditClick)
                .padding(horizontal = 12.dp, vertical = 14.dp),
        )
    }

    state.edit?.let { form ->
        NameAndColorSheet(
            placeholder = "Client name",
            suggestedColor = form.suggestedColor,
            tone = form.tone,
            initialName = form.name,
            initialColor = form.colorHex,
            actionLabel = "SAVE",
            deleteLabel = "Delete client",
            onDelete = viewModel::onDeleteClientRequest,
            onDismiss = viewModel::onEditDismiss,
            onAdd = viewModel::onSaveClient,
        )
    }
    state.confirmDelete?.let {
        ConfirmDeleteDialog(it, onConfirm = viewModel::onConfirmDelete, onDismiss = viewModel::onCancelDelete)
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
private fun ClientHeader(name: String, dateTime: String, colors: SurfaceColors, onOpenHistory: () -> Unit) {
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
            // Opens this client's session history. TODO(phase 6): becomes the Calendar.
            CalendarIcon(colors.title, modifier = Modifier.clickable(onClick = onOpenHistory))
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
        Text("Jobs", style = TimelyTheme.type.homeHeader, color = colors.muted, modifier = Modifier.weight(1f))
        Box(Modifier.clickable(onClick = onAddClick).padding(8.dp)) {
            PlusIcon(colors.text)
        }
    }
}

/**
 * A job ribbon, sized like Home's: "Mobile App / iOS and Android App" with the total on the right,
 * in the job's color. Swipe left to delete (after a confirmation).
 */
@Composable
private fun JobRibbon(job: JobRow, screenHex: String, onClick: () -> Unit, onDelete: () -> Unit) {
    val colors = ribbonColorsOn(job.colorHex, screenHex)
    val type = TimelyTheme.type
    SwipeableRibbon(color = colors.background, onClick = onClick, onDelete = onDelete) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val label = buildAnnotatedString {
                append(job.name)
                job.description?.let { withStyle(type.ribbonJob.toSpanStyle()) { append(" / $it") } }
            }
            Text(label, style = type.ribbon, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Text(job.total, style = type.ribbonJob, color = colors.text)
        }
    }
}
