package com.taicedtea.timely.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taicedtea.timely.theme.Spacing
import com.taicedtea.timely.theme.TimelyTheme
import com.taicedtea.timely.theme.bandColors
import com.taicedtea.timely.theme.surfaceColors
import com.taicedtea.timely.ui.BackButton
import com.taicedtea.timely.ui.SessionRibbon
import com.taicedtea.timely.ui.StatusBarIcons
import com.taicedtea.timely.ui.SwipeToDelete
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

// TODO(design): History. No frame yet; a simple list for testing until the Phase 6 Calendar.
@Composable
fun HistoryScreen(
    clientId: Long?,
    onBack: () -> Unit,
    viewModel: HistoryViewModel = koinViewModel(key = "history-$clientId") { parametersOf(clientId ?: -1L) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // One client: that client's color. Everyone: the day/night palette.
    val palette = TimelyTheme.palette
    val clientColors = state.colorHex?.let { surfaceColors(it) }
    val background = clientColors?.background ?: palette.background
    val text = clientColors?.text ?: palette.text
    val muted = clientColors?.muted ?: palette.header
    StatusBarIcons(dark = clientColors?.isLight ?: palette.isDay)

    Box(Modifier.fillMaxSize().background(background)) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(Spacing.ribbonGap),
            contentPadding = PaddingValues(bottom = 40.dp),
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        ) {
            item {
                Column(Modifier.padding(start = Spacing.homeEdge, end = Spacing.homeEdge, top = 56.dp, bottom = 8.dp)) {
                    Text("History", style = TimelyTheme.type.homeHeader, color = text)
                    Text(state.subtitle, style = TimelyTheme.type.meta, color = muted)
                }
            }
            if (!state.isLoading && state.days.isEmpty()) {
                item {
                    Text(
                        "No finished sessions yet.",
                        style = TimelyTheme.type.listMedium,
                        color = text,
                        modifier = Modifier.padding(horizontal = Spacing.homeEdge, vertical = 16.dp),
                    )
                }
            }
            state.days.forEach { day ->
                item(key = "day-${day.label}") { DayHeader(day, text) }
                items(day.sessions, key = { it.id }) { session ->
                    SwipeToDelete(onDelete = { viewModel.onDeleteSession(session.id) }) { _ ->
                        // On a client's own color, rows use the lighter band so a job in the
                        // client's color doesn't disappear into the background.
                        val rowColors = session.colorHex?.let { if (clientColors != null) bandColors(it) else surfaceColors(it) }
                            ?: bandColors(state.colorHex ?: "#FAF9F6")
                        SessionRibbon(
                            bold = session.clientName,
                            light = session.jobName,
                            worked = session.worked,
                            details = listOf(session.range) + session.pauses,
                            notes = session.notes,
                            colors = rowColors,
                        )
                    }
                }
            }
        }
        BackButton(text, onClick = onBack, modifier = Modifier.statusBarsPadding().padding(start = 8.dp, top = 8.dp))
    }
}

@Composable
private fun DayHeader(day: HistoryDay, color: Color) {
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.fillMaxWidth().padding(start = Spacing.homeEdge, end = Spacing.ribbonText, top = 20.dp),
    ) {
        Text(day.label, style = TimelyTheme.type.ribbon, color = color, modifier = Modifier.weight(1f))
        Text(day.total, style = TimelyTheme.type.ribbonJob, color = color)
    }
}
