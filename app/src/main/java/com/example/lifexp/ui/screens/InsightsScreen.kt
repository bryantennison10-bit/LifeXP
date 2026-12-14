package com.example.lifexp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lifexp.ui.AppViewModelProvider
import com.example.lifexp.ui.components.Entrance
import com.example.lifexp.ui.components.ScreenHeader
import com.example.lifexp.ui.components.animateCount
import com.example.lifexp.ui.components.animateGrow
import com.example.lifexp.ui.components.XPCard
import com.example.lifexp.ui.theme.xp
import com.example.lifexp.ui.util.formatDuration
import com.example.lifexp.ui.viewmodel.ChartBar
import com.example.lifexp.ui.viewmodel.InsightRange
import com.example.lifexp.ui.viewmodel.InsightsViewModel
import kotlin.math.roundToInt

private val moodFaces = listOf("😞", "😕", "😐", "🙂", "😄")

@Composable
fun InsightsScreen(
    modifier: Modifier = Modifier,
    viewModel: InsightsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(modifier.fillMaxSize()) {
        ScreenHeader("Insights")

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InsightRange.entries.forEach { r ->
                FilterChip(
                    selected = state.range == r,
                    onClick = { viewModel.setRange(r) },
                    label = { Text(r.label) }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---- productivity score ----
            val scoreBar by animateGrow(state.score / 100f, label = "scoreBar")
            val scoreShown = animateCount(state.score)
            Entrance(0, Modifier.fillMaxWidth()) {
            XPCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Productivity score",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "$scoreShown%",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { scoreBar },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (state.totalTasks == 0) "No tasks in this period yet."
                    else "${state.completedTasks} of ${state.totalTasks} tasks completed",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                state.bestWeekday?.let {
                    Text(
                        "Most productive day: $it",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "Level ${state.level} · ${state.totalXp} XP total",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.xp.gold
                )
            }
            }

            // ---- stat tiles ----
            Entrance(1, Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Done", animateCount(state.completedTasks).toString(), MaterialTheme.xp.success, Modifier.weight(1f))
                    StatTile("Missed", animateCount(state.missedTasks).toString(), MaterialTheme.xp.danger, Modifier.weight(1f))
                    StatTile("XP earned", animateCount(state.xpEarned).toString(), MaterialTheme.xp.gold, Modifier.weight(1f))
                }
            }

            // ---- tasks per day ----
            SectionCard("Tasks per day", 2) {
                if (state.totalTasks == 0) {
                    EmptyHint("Add and complete some tasks to see your chart.")
                } else {
                    BarChart(state.taskBars, MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Dark bar = completed, light bar = planned",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // ---- planned vs actual ----
            SectionCard("Planned vs actual time", 3) {
                if (state.timedTaskCount == 0) {
                    EmptyHint("Complete tasks that have planned minutes to compare plan and reality.")
                } else {
                    val maxMin = maxOf(state.plannedMinutes, state.actualMinutes, 1).toFloat()
                    HBar(
                        "Planned",
                        formatDuration(state.plannedMinutes),
                        state.plannedMinutes / maxMin,
                        MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.height(8.dp))
                    HBar(
                        "Actual",
                        formatDuration(state.actualMinutes),
                        state.actualMinutes / maxMin,
                        MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    val pct = if (state.plannedMinutes == 0) 0
                    else (state.actualMinutes * 100f / state.plannedMinutes).roundToInt()
                    Text(
                        when {
                            pct <= 100 -> "You used $pct% of your planned time across ${state.timedTaskCount} tasks."
                            else -> "Tasks ran ${pct - 100}% over plan across ${state.timedTaskCount} tasks."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // ---- categories ----
            SectionCard("Completed by category", 4) {
                if (state.categories.isEmpty()) {
                    EmptyHint("Nothing completed in this period yet.")
                } else {
                    val max = state.categories.maxOf { it.count }.toFloat()
                    state.categories.forEachIndexed { i, c ->
                        if (i > 0) Spacer(Modifier.height(8.dp))
                        HBar(c.category.label, c.count.toString(), c.count / max, MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // ---- habits ----
            SectionCard("Habit consistency", 5) {
                if (state.habits.isEmpty()) {
                    EmptyHint("Add habits in the Habits tab to track consistency.")
                } else {
                    state.habits.forEachIndexed { i, h ->
                        if (i > 0) Spacer(Modifier.height(8.dp))
                        val streak = if (h.streak > 0) " · 🔥 ${h.streak}" else ""
                        HBar(
                            h.name,
                            "${h.doneDays}/${state.range.days} days$streak",
                            h.rate,
                            MaterialTheme.xp.success
                        )
                    }
                }
            }

            // ---- focus ----
            SectionCard("Focus time", 6) {
                if (state.focusSessions == 0) {
                    EmptyHint("Run a focus session from Home to see your focus time here.")
                } else {
                    Text(
                        "${formatDuration(state.focusMinutes)} across ${state.focusSessions} " +
                            if (state.focusSessions == 1) "session" else "sessions",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    BarChart(state.focusBars, MaterialTheme.colorScheme.tertiary)
                }
            }

            // ---- mood ----
            SectionCard("Mood", 7) {
                val avg = state.avgMood
                if (avg == null) {
                    EmptyHint("Write journal entries to see your mood trend.")
                } else {
                    val face = moodFaces[avg.roundToInt().coerceIn(1, 5) - 1]
                    Text(
                        "$face  Average ${"%.1f".format(avg)} / 5 · ${state.moodEntries} entries",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    BarChart(state.moodBars, MaterialTheme.colorScheme.secondary)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    XPCard(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SectionCard(title: String, index: Int, content: @Composable () -> Unit) {
    Entrance(index, Modifier.fillMaxWidth()) {
        XPCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Horizontal progress-style bar with a label on the left and a value on the right. */
@Composable
private fun HBar(label: String, valueText: String, fraction: Float, color: Color) {
    val grown by animateGrow(fraction, label = "hbar")
    Column {
        Row {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(grown.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

/** Simple vertical bar chart built from boxes (no chart library needed). */
@Composable
private fun BarChart(bars: List<ChartBar>, color: Color) {
    val gap = if (bars.size > 10) 2.dp else 6.dp
    val track = color.copy(alpha = 0.18f)
    // Bars rise one after another the first time they appear.
    val grow by animateGrow(1f, label = "bars")

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEachIndexed { i, bar ->
                val g = ((grow * (1f + 0.05f * bars.size)) - i * 0.05f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (bar.backFraction > 0f) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(bar.backFraction.coerceIn(0.04f, 1f) * g)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(track)
                        )
                    }
                    if (bar.fraction > 0f) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(bar.fraction.coerceIn(0.04f, 1f) * g)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(if (bar.isToday) color else color.copy(alpha = 0.7f))
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            bars.forEach { bar ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        bar.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (bar.isToday) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(unbounded = true)
                    )
                }
            }
        }
    }
}
