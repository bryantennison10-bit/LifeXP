package com.example.lifexp.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lifexp.data.model.HabitUi
import com.example.lifexp.ui.AppViewModelProvider
import com.example.lifexp.ui.components.AppDialog
import com.example.lifexp.ui.components.Entrance
import com.example.lifexp.ui.components.ScreenHeader
import com.example.lifexp.ui.components.XPCard
import com.example.lifexp.ui.theme.xp
import com.example.lifexp.ui.util.todayEpochDay
import com.example.lifexp.ui.viewmodel.HabitsViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HabitDetailScreen(
    habitId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val ui = state.items.find { it.habit.id == habitId }
    val today = todayEpochDay()
    var month by remember { mutableStateOf(YearMonth.now()) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(ui?.habit?.name ?: "Habit", onBack = onBack)

        if (ui != null) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val monthCount = ui.doneDays.count {
                    val d = LocalDate.ofEpochDay(it)
                    YearMonth.from(d) == month
                }
                Entrance(0, Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatBox("Current streak", "${ui.currentStreak}d", "🔥")
                        StatBox("Best streak", "${ui.bestStreak}d", "🏆")
                    }
                }
                Entrance(1, Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatBox("This month", "$monthCount/${month.lengthOfMonth()}", "📅")
                        StatBox("Total days", ui.doneDays.size.toString(), "✅")
                    }
                }

                Entrance(2, Modifier.fillMaxWidth()) {
                    MonthHeatmap(
                        ui = ui,
                        month = month,
                        today = today,
                        onPrev = { month = month.minusMonths(1) },
                        onNext = { month = month.plusMonths(1) }
                    )
                }

                Entrance(3, Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.setDone(ui.habit.id, today, !ui.doneToday) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (ui.doneToday) "Done today ✓  (tap to undo)" else "Mark done today")
                    }
                }
                TextButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.padding(start = 6.dp))
                    Text("Delete habit", color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (confirmDelete && ui != null) {
        AppDialog(
            onDismissRequest = { confirmDelete = false },
            emoji = "🗑️",
            title = "Delete \"${ui.habit.name}\"?",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                confirmDelete = false
                viewModel.delete(ui.habit)
                onBack()
            }
        ) {
            Text("Its whole history and streaks will be removed.")
        }
    }
}

@Composable
private fun RowScope.StatBox(label: String, value: String, emoji: String) {
    XPCard(modifier = Modifier.weight(1f)) {
        Text(emoji, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MonthHeatmap(
    ui: HabitUi,
    month: YearMonth,
    today: Long,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val firstOffset = month.atDay(1).dayOfWeek.value - 1 // Monday = 0
    val daysInMonth = month.lengthOfMonth()
    val rows = (firstOffset + daysInMonth + 6) / 7
    val title = month.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))

    XPCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onNext) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
            }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                Text(
                    d,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        repeat(rows) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val dayNum = row * 7 + col - firstOffset + 1
                    if (dayNum in 1..daysInMonth) {
                        val epochDay = month.atDay(dayNum).toEpochDay()
                        DayCell(
                            dayNum = dayNum,
                            done = epochDay in ui.doneDays,
                            isToday = epochDay == today,
                            isFuture = epochDay > today
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DayCell(dayNum: Int, done: Boolean, isToday: Boolean, isFuture: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    val cellColor by animateColorAsState(
        targetValue = if (done) MaterialTheme.xp.success else Color.Transparent,
        animationSpec = tween(300),
        label = "dayCell"
    )
    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .padding(3.dp)
            .clip(CircleShape)
            .background(cellColor)
            .then(if (isToday) Modifier.border(1.5.dp, primary, CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            dayNum.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = when {
                done -> androidx.compose.ui.graphics.Color.White
                isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
