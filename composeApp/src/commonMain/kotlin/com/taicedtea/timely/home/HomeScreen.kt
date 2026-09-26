package com.taicedtea.timely.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taicedtea.timely.theme.Emphasis
import com.taicedtea.timely.theme.Spacing
import com.taicedtea.timely.theme.TimelyColors
import com.taicedtea.timely.theme.TimelyTheme
import com.taicedtea.timely.ui.CalendarIcon
import com.taicedtea.timely.ui.ClockText
import com.taicedtea.timely.ui.PlusIcon
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onOpenClient: (clientId: Long, startAddingJob: Boolean) -> Unit,
    onOpenTimer: (jobId: Long) -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is HomeEffect.OpenClient -> onOpenClient(effect.clientId, effect.startAddingJob)
                is HomeEffect.OpenTimer -> onOpenTimer(effect.jobId)
            }
        }
    }

    Column(Modifier.fillMaxSize().background(TimelyColors.AppGreen)) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            Wordmark()
            if (!state.isLoading) {
                if (state.hasRecent) {
                    RecentSection(state.recent, onClick = viewModel::onRecentClick)
                    Spacer(Modifier.height(Spacing.sectionGap))
                }
                ClientsSection(
                    clients = state.clients,
                    onAddClick = viewModel::onAddClientClick,
                    onClientClick = viewModel::onClientClick,
                )
            }
        }
        BottomPanel(state.panel, onClick = viewModel::onPanelClick)
    }

    state.addClient?.let { form ->
        AddClientSheet(
            suggestedColor = form.suggestedColor,
            tone = form.tone,
            onDismiss = viewModel::onAddClientDismiss,
            onCreate = viewModel::onCreateClient,
        )
    }
}

@Composable
private fun Wordmark() {
    Text(
        text = "Timely",
        style = TimelyTheme.type.wordmark,
        color = TimelyColors.Paper.copy(alpha = Emphasis.Wordmark),
        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

@Composable
private fun SectionHeader(title: String, trailing: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = Spacing.homeEdge, end = Spacing.homeEdge),
    ) {
        Text(title, style = TimelyTheme.type.display, color = TimelyColors.Paper, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
private fun RecentSection(items: List<RecentItem>, onClick: (jobId: Long) -> Unit) {
    SectionHeader("Recent") {
        // TODO(phase 6): open the all-clients Calendar.
        CalendarIcon(TimelyColors.Paper.copy(alpha = Emphasis.Icon))
    }
    Spacer(Modifier.height(14.dp))
    items.forEach { item ->
        // "Totim / ios app": client in bold, job in regular.
        val label = buildAnnotatedString {
            append(item.clientName)
            withStyle(SpanStyle(fontWeight = FontWeight.Normal)) { append(" / ${item.jobName}") }
        }
        HomeListItem(onClick = { onClick(item.jobId) }) {
            Text(
                label,
                style = TimelyTheme.type.listMedium,
                color = TimelyColors.Paper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ClientsSection(
    clients: List<ClientItem>,
    onAddClick: () -> Unit,
    onClientClick: (Long) -> Unit,
) {
    SectionHeader("Clients") {
        Box(Modifier.clickable(onClick = onAddClick).padding(8.dp)) {
            PlusIcon(TimelyColors.Paper)
        }
    }
    if (clients.isEmpty()) {
        Text(
            text = "Add your first client!",
            style = TimelyTheme.type.listMedium,
            color = TimelyColors.Paper,
            modifier = Modifier.padding(start = Spacing.homeEdge, top = 16.dp),
        )
        return
    }
    Spacer(Modifier.height(14.dp))
    clients.forEach { client ->
        HomeListItem(onClick = { onClientClick(client.id) }) {
            Text(client.name, style = TimelyTheme.type.listLarge, color = TimelyColors.Paper)
        }
    }
}

/** A tappable list line, indented under its section header. */
@Composable
private fun HomeListItem(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = Spacing.homeEdge + Spacing.listIndent, end = Spacing.homeEdge, top = 8.dp, bottom = 8.dp),
    ) {
        content()
    }
}

/**
 * The bottom panel: "resume last job" with a faint 00:00:00, or the live session.
 * TODO(phase 5): swipe to switch to "start quick timer" (mint panel).
 */
@Composable
private fun BottomPanel(panel: PanelState, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .background(TimelyColors.PanelGreen)
            .clickable(enabled = panel.isEnabled, onClick = onClick)
            .navigationBarsPadding()
            .height(PanelHeight),
    ) {
        Text(
            text = panel.label,
            style = TimelyTheme.type.listMedium,
            color = TimelyColors.Paper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Spacing.homeEdge),
        )
        ClockText(panel.time, color = TimelyColors.Paper.copy(alpha = if (panel.isLive) Emphasis.Full else Emphasis.Faint))
    }
}

// The panel is 277pt tall in the 874pt frame; the home indicator area is added below it.
private val PanelHeight = 245.dp
