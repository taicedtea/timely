package com.taicedtea.timely.timer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taicedtea.timely.theme.Spacing
import com.taicedtea.timely.theme.SurfaceColors
import com.taicedtea.timely.theme.TimelyTheme
import com.taicedtea.timely.theme.accentColors
import com.taicedtea.timely.theme.bandColors
import com.taicedtea.timely.theme.clockColors
import com.taicedtea.timely.theme.clockColorsInCircle
import com.taicedtea.timely.theme.surfaceColors
import com.taicedtea.timely.ui.BackButton
import com.taicedtea.timely.ui.BarButton
import com.taicedtea.timely.ui.CalendarIcon
import com.taicedtea.timely.ui.ClockText
import com.taicedtea.timely.ui.dismissKeyboardOnTap
import com.taicedtea.timely.ui.StatusBarIcons
import com.taicedtea.timely.ui.TimelyTextField
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TimerScreen(
    jobId: Long,
    onClose: () -> Unit,
    onOpenTimer: (jobId: Long) -> Unit,
    onOpenHistory: (clientId: Long) -> Unit,
    viewModel: TimerViewModel = koinViewModel(key = "timer-$jobId") { parametersOf(jobId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                TimerEffect.Close -> onClose()
                is TimerEffect.OpenTimer -> onOpenTimer(effect.jobId)
            }
        }
    }
    // On the notes page, system back / iOS edge swipe returns to the timer instead of leaving.
    BackHandler(enabled = state.stage == TimerStage.Finished) { viewModel.onBack() }

    val colors = surfaceColors(state.colorHex)
    StatusBarIcons(dark = colors.isLight)
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.background)) {
        if (state.stage == TimerStage.Loading) return@BoxWithConstraints
        val pageHeight = maxHeight
        val fullCircle = runningCircle(maxWidth)

        AnimatedContent(
            targetState = state.stage == TimerStage.Finished,
            transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(250)) },
        ) { isFinished ->
            if (isFinished) {
                NotesPage(state, colors, viewModel::onNotesChange, viewModel::onSubmit)
            } else {
                TimerPage(state, colors, pageHeight, fullCircle, viewModel, onOpenHistory)
            }
        }
        BackButton(colors.text, onClick = viewModel::onBack, modifier = Modifier.statusBarsPadding().padding(start = 8.dp, top = 8.dp))
    }
}

@Composable
private fun TimerPage(
    state: TimerUiState,
    colors: SurfaceColors,
    pageHeight: Dp,
    fullCircle: Dp,
    viewModel: TimerViewModel,
    onOpenHistory: (clientId: Long) -> Unit,
) {
    // One value drives the whole start animation: circle size and digit strength. Opening a
    // session that's been going a while shows it full-size; one started a moment ago grows in.
    val target = if (state.stage == TimerStage.Running) 1f else 0f
    val progress = remember { Animatable(if (state.stage == TimerStage.Running && !state.isFreshStart) 1f else 0f) }
    LaunchedEffect(target) {
        progress.animateTo(target, tween(durationMillis = 700, easing = FastOutSlowInEasing))
    }
    val historyColors = bandColors(state.colorHex)

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = if (state.isActive) EndBarHeight + 48.dp else 48.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.rowGap),
            modifier = Modifier.fillMaxSize(),
        ) {
            // The timer fills the first screen; history is below the fold.
            item {
                Box(Modifier.fillMaxWidth().height(pageHeight)) {
                    TimerHeader(state.clientName, state.jobName, colors, onOpenHistory = { state.clientId?.let(onOpenHistory) })
                    ClockFace(
                        time = state.clock,
                        progress = progress.value,
                        fullDiameter = fullCircle,
                        outside = clockColors(state.colorHex, running = false) to clockColors(state.colorHex, running = true),
                        inside = clockColorsInCircle(running = false) to clockColorsInCircle(running = true),
                        onTap = viewModel::onCircleTap,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    StatusLine(state, colors, fullCircle, Modifier.align(Alignment.Center), viewModel::onBlockedClick)
                }
            }
            if (state.history.isNotEmpty()) {
                item { SessionsHeader(colors) }
                items(state.history, key = { it.id }) { SessionRow(it, historyColors, onDelete = { viewModel.onDeleteSession(it.id) }) }
            }
        }
        EndBar(visible = state.isActive, onHoldComplete = viewModel::onHoldComplete)
    }
}

/** Client name as the title and job name underneath, with the calendar shortcut (frame layout). */
@Composable
private fun TimerHeader(clientName: String, jobName: String, colors: SurfaceColors, onOpenHistory: (() -> Unit)? = null) {
    Column(Modifier.statusBarsPadding().padding(start = 32.dp, end = 32.dp, top = 56.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                clientName,
                style = TimelyTheme.type.timerTitle,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            // Opens this client's session history. TODO(phase 6): becomes the Calendar.
            CalendarIcon(colors.text, modifier = if (onOpenHistory != null) Modifier.clickable(onClick = onOpenHistory) else Modifier)
        }
        Text(jobName, style = TimelyTheme.type.timerSubtitle, color = colors.text, modifier = Modifier.padding(start = 13.dp))
    }
}

/**
 * A line under the circle: "paused" while paused, or which other session is holding the timer.
 * TODO(design): neither state has a frame yet.
 */
@Composable
private fun StatusLine(state: TimerUiState, colors: SurfaceColors, fullCircle: Dp, modifier: Modifier, onBlockedClick: () -> Unit) {
    val blocked = state.blockedBy
    val text = when {
        state.stage == TimerStage.Paused -> "paused · tap to resume"
        blocked != null -> (if (blocked.isPaused) "Paused on " else "Running on ") + blocked.label
        else -> null
    }
    AnimatedVisibility(visible = text != null, enter = fadeIn(), exit = fadeOut(), modifier = modifier.padding(top = fullCircle / 2 + 40.dp)) {
        Text(
            text.orEmpty(),
            style = TimelyTheme.type.meta,
            color = colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .then(if (blocked != null) Modifier.clickable(onClick = onBlockedClick) else Modifier),
        )
    }
}

/** After ending: the final time, an optional notes box, and SUBMIT ("Timer - End" frame). */
@Composable
private fun NotesPage(
    state: TimerUiState,
    colors: SurfaceColors,
    onNotesChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    // Tapping anywhere outside the notes box lowers the keyboard.
    Column(Modifier.fillMaxSize().imePadding().dismissKeyboardOnTap()) {
        TimerHeader(state.clientName, state.jobName, colors)
        Spacer(Modifier.height(40.dp))
        ClockText(state.clock, color = colors.text, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(28.dp))
        TimelyTextField(
            value = state.notes,
            onValueChange = onNotesChange,
            placeholder = "What did you do during this time?\nWrite it down here! (if you want)",
            colors = bandColors(state.colorHex),
            singleLine = false,
            minHeight = 200.dp,
        )
        Spacer(Modifier.weight(1f))
        BarButton(label = "SUBMIT", colors = accentColors(state.colorHex), enabled = true, onClick = onSubmit)
    }
}
