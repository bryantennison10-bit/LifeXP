package com.example.lifexp.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lifexp.ui.AppViewModelProvider
import com.example.lifexp.ui.components.Entrance
import com.example.lifexp.ui.components.ScreenHeader
import com.example.lifexp.ui.components.XPCard
import com.example.lifexp.ui.util.dayLabel
import com.example.lifexp.ui.util.formatDuration
import com.example.lifexp.ui.util.formatTimeOfDay
import com.example.lifexp.ui.util.millisToMinutesOfDay
import com.example.lifexp.ui.viewmodel.FocusViewModel
import com.example.lifexp.ui.viewmodel.TimerPhase
import kotlin.math.ceil

private val Presets = listOf(15, 25, 45, 60)

@Composable
fun FocusScreen(
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FocusViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val timer = state.timer
    val active = timer.phase != TimerPhase.IDLE
    val running = timer.phase == TimerPhase.RUNNING

    // Back during a session switches to Home the way a tab tap does, so the timer is kept.
    BackHandler(enabled = active, onBack = onBackToHome)

    // Keep the screen awake while a session is running.
    val view = LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    Column(modifier.fillMaxSize()) {
        ScreenHeader("Focus Timer")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Entrance(0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Presets.forEach { m ->
                        FilterChip(
                            selected = timer.selectedMinutes == m,
                            enabled = !active,
                            onClick = { viewModel.selectMinutes(m) },
                            label = { Text("$m min") }
                        )
                    }
                }
            }

            // The ring sweeps smoothly between ticks and gently "breathes" while a session runs.
            val ringProgress by animateFloatAsState(
                targetValue = timer.progress,
                animationSpec = tween(900, easing = LinearEasing),
                label = "ringProgress"
            )
            val breathing = rememberInfiniteTransition(label = "breathing")
            val breatheScale = breathing.animateFloat(
                initialValue = 1f,
                targetValue = 1.035f,
                animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "breatheScale"
            )

            // ---- the ring ----
            Entrance(1) {
            Box(modifier = Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { ringProgress },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // read here (draw phase) so the pulse doesn't recompose the whole screen
                            val s = if (running) breatheScale.value else 1f
                            scaleX = s
                            scaleY = s
                        },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeWidth = 14.dp,
                    strokeCap = StrokeCap.Round
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val totalSeconds = ceil(timer.remainingMs / 1000.0).toInt()
                    Text(
                        "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        when (timer.phase) {
                            TimerPhase.IDLE -> "Ready to focus"
                            TimerPhase.RUNNING -> "Stay focused…"
                            TimerPhase.PAUSED -> "Paused"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            }

            // ---- controls ----
            Entrance(2) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(targetState = timer.phase, label = "mainButton") { phase ->
                    when (phase) {
                        TimerPhase.IDLE -> Button(onClick = viewModel::start) { Text("Start") }
                        TimerPhase.RUNNING -> Button(onClick = viewModel::pause) { Text("Pause") }
                        TimerPhase.PAUSED -> Button(onClick = viewModel::start) { Text("Resume") }
                    }
                }
                AnimatedVisibility(
                    visible = active,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (timer.elapsedMs >= 60_000L) {
                            OutlinedButton(onClick = viewModel::stopAndSave) { Text("Finish early") }
                        }
                        TextButton(onClick = viewModel::reset) { Text("Reset") }
                    }
                }
            }
            }

            // ---- today ----
            Entrance(3, Modifier.fillMaxWidth()) {
            XPCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Today",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (state.todaySessions == 0) "No focus sessions yet. Start your first one!"
                    else "${formatDuration(state.todayMinutes)} focused · " +
                        "${state.todaySessions} ${if (state.todaySessions == 1) "session" else "sessions"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            }

            // ---- recent ----
            if (state.recent.isNotEmpty()) {
                Entrance(4, Modifier.fillMaxWidth()) {
                XPCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Recent sessions",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    state.recent.forEach { s ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${dayLabel(s.epochDay)} · ${formatTimeOfDay(millisToMinutesOfDay(s.startedAtMillis))}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                formatDuration(s.durationMinutes),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    timer.finishedMinutes?.let { minutes ->
        AlertDialog(
            onDismissRequest = viewModel::dismissFinished,
            title = { Text("Session complete! 🎉") },
            text = { Text("You focused for ${formatDuration(minutes)}. Great work!") },
            confirmButton = {
                TextButton(onClick = viewModel::dismissFinished) { Text("Done") }
            }
        )
    }
}
