package com.taicedtea.timely

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.window.ComposeUIViewController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taicedtea.timely.client.ClientDetailScreen
import com.taicedtea.timely.history.HistoryScreen
import com.taicedtea.timely.home.HomeScreen
import com.taicedtea.timely.theme.TimelyTheme
import org.koin.compose.viewmodel.koinViewModel

// TEMPORARY: while the iOS app moves to SwiftUI, screens that haven't been ported yet are
// hosted one at a time inside the SwiftUI navigation stack. Navigation goes through Swift.

fun HomeViewController(
    onOpenClient: (clientId: Long, startAddingJob: Boolean) -> Unit,
    onOpenTimer: (jobId: Long) -> Unit,
    onOpenHistory: () -> Unit,
) = hosted { HomeScreen(onOpenClient, onOpenTimer, onOpenHistory) }

fun ClientDetailViewController(
    clientId: Long,
    startAddingJob: Boolean,
    onOpenTimer: (jobId: Long) -> Unit,
    onOpenHistory: () -> Unit,
    onBack: () -> Unit,
) = hosted { ClientDetailScreen(clientId, startAddingJob, onOpenTimer, onOpenHistory, onBack) }

/** [clientId] null shows every client. */
fun HistoryViewController(clientId: Long?, onBack: () -> Unit) = hosted { HistoryScreen(clientId, onBack) }

private fun hosted(content: @Composable () -> Unit) = ComposeUIViewController {
    val appViewModel: AppViewModel = koinViewModel()
    val isDay by appViewModel.isDay.collectAsStateWithLifecycle()
    TimelyTheme(isDay = isDay, content = content)
}
