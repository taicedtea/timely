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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.taicedtea.timely.theme.HomeHeaderColor
import com.taicedtea.timely.theme.surfaceColors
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
                    RecentSection(
                        items = state.recent,
                        onClick = viewModel::onRecentClick,
                        onRemove = viewModel::onRemoveFromRecent,
                    )
                    Spacer(Modifier.height(32.dp))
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
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

@Composable
private fun SectionHeader(title: String, trailing: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = Spacing.homeEdge, end = Spacing.homeEdge),
    ) {
        Text(title, style = TimelyTheme.type.homeHeader, color = HomeHeaderColor, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Ribbons show three at a time; more scroll inside the section. */
private val ThreeRibbons = Spacing.ribbonHeight * 3 + Spacing.ribbonGap * 2

@Composable
private fun RibbonList(content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(Spacing.ribbonGap),
        modifier = Modifier.fillMaxWidth().heightIn(max = ThreeRibbons),
        content = content,
    )
}

@Composable
private fun RecentSection(
    items: List<RecentItem>,
    onClick: (jobId: Long) -> Unit,
    onRemove: (jobId: Long) -> Unit,
) {
    SectionHeader("Recent") {
        // TODO(phase 6): open the all-clients Calendar.
        CalendarIcon(HomeHeaderColor, width = 37.dp)
    }
    Spacer(Modifier.height(14.dp))
    RibbonList {
        items(items, key = { it.jobId }) { item ->
            SwipeableRibbon(
                colorHex = item.colorHex,
                onClick = { onClick(item.jobId) },
                onRemove = { onRemove(item.jobId) },
            ) {
                RecentLabel(item)
            }
        }
    }
}

/** "Totim / iOS App": client large and bold, job smaller, in whichever of dark/light reads on the job's color. */
@Composable
private fun RecentLabel(item: RecentItem) {
    val type = TimelyTheme.type
    val label = buildAnnotatedString {
        append(item.clientName)
        withStyle(type.ribbonJob.toSpanStyle()) { append(" / ${item.jobName}") }
    }
    Text(
        label,
        style = type.ribbon,
        color = surfaceColors(item.colorHex).text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ClientsSection(
    clients: List<ClientItem>,
    onAddClick: () -> Unit,
    onClientClick: (Long) -> Unit,
) {
    SectionHeader("Clients") {
        Box(Modifier.clickable(onClick = onAddClick).padding(8.dp)) {
            PlusIcon(HomeHeaderColor, iconSize = 29.dp)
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
    RibbonList {
        items(clients, key = { it.id }) { client ->
            Ribbon(colorHex = client.colorHex, onClick = { onClientClick(client.id) }) {
                Text(
                    client.name,
                    style = TimelyTheme.type.ribbon,
                    color = surfaceColors(client.colorHex).text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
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
            text = panel.label(),
            style = TimelyTheme.type.panelLabel,
            color = TimelyColors.Paper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Spacing.homeEdge),
        )
        ClockText(panel.time, color = TimelyColors.Paper.copy(alpha = if (panel.isLive) Emphasis.Full else Emphasis.Faint))
    }
}

/** "Resume Totim / ios App": action and client bold, job regular. */
private fun PanelState.label() = buildAnnotatedString {
    append(listOfNotNull(action.takeIf { it.isNotEmpty() }, clientName).joinToString(" "))
    jobName?.let { withStyle(SpanStyle(fontWeight = FontWeight.Normal)) { append(" / $it") } }
}

// The panel is 178pt tall in the 874pt frame; the home indicator area is added below it.
private val PanelHeight = 144.dp
