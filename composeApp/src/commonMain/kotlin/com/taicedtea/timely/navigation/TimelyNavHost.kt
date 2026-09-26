package com.taicedtea.timely.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.taicedtea.timely.AppViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.taicedtea.timely.client.ClientDetailScreen
import com.taicedtea.timely.history.HistoryScreen
import com.taicedtea.timely.home.HomeScreen
import com.taicedtea.timely.timer.TimerScreen

/** Every screen and how to reach it. See the navigation map in PURPOSE.md. */
private object Routes {
    const val HOME = "home"
    const val CLIENT = "client/{clientId}?addJob={addJob}"
    const val TIMER = "timer/{jobId}"
    const val HISTORY = "history?clientId={clientId}"

    fun client(clientId: Long, startAddingJob: Boolean) = "client/$clientId?addJob=$startAddingJob"
    fun timer(jobId: Long) = "timer/$jobId"

    /** Every client's sessions, or one client's. */
    fun history(clientId: Long?) = "history?clientId=${clientId ?: AllClients}"
    const val AllClients = -1L
}

@Composable
fun TimelyNavHost(appViewModel: AppViewModel) {
    val navController = rememberNavController()

    // If the app was closed with a session still going, reopen its Timer (on top of Home).
    var checkedActiveTimer by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!checkedActiveTimer) {
            checkedActiveTimer = true
            appViewModel.activeJobIdAtLaunch()?.let { navController.navigate(Routes.timer(it)) }
            // TODO(phase 5): an active Quick Timer (no job) opens the Quick Timer screen.
        }
    }

    NavHost(navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenClient = { clientId, startAddingJob ->
                    navController.navigate(Routes.client(clientId, startAddingJob))
                },
                onOpenTimer = { jobId -> navController.navigate(Routes.timer(jobId)) },
                onOpenHistory = { navController.navigate(Routes.history(null)) },
            )
        }
        composable(
            Routes.CLIENT,
            arguments = listOf(
                navArgument("clientId") { type = NavType.LongType },
                navArgument("addJob") { type = NavType.BoolType; defaultValue = false },
            ),
        ) { entry ->
            val (clientId, startAddingJob) = entry.arguments!!.read { getLong("clientId") to getBoolean("addJob") }
            ClientDetailScreen(
                clientId = clientId,
                startAddingJob = startAddingJob,
                onOpenTimer = { jobId -> navController.navigate(Routes.timer(jobId)) },
                onOpenHistory = { navController.navigate(Routes.history(clientId)) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            Routes.TIMER,
            arguments = listOf(navArgument("jobId") { type = NavType.LongType }),
        ) { entry ->
            TimerScreen(
                jobId = entry.arguments!!.read { getLong("jobId") },
                onClose = { navController.popBackStack() },
                onOpenTimer = { otherJobId ->
                    navController.navigate(Routes.timer(otherJobId)) {
                        popUpTo(Routes.TIMER) { inclusive = true }
                    }
                },
                onOpenHistory = { clientId -> navController.navigate(Routes.history(clientId)) },
            )
        }
        composable(
            Routes.HISTORY,
            arguments = listOf(navArgument("clientId") { type = NavType.LongType; defaultValue = Routes.AllClients }),
        ) { entry ->
            val clientId = entry.arguments!!.read { getLong("clientId") }
            HistoryScreen(
                clientId = clientId.takeIf { it != Routes.AllClients },
                onBack = { navController.popBackStack() },
            )
        }
    }
}
