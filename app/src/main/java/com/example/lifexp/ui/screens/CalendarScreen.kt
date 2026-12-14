package com.example.lifexp.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lifexp.data.model.TaskItem
import com.example.lifexp.data.model.TaskStatus
import com.example.lifexp.ui.AppViewModelProvider
import com.example.lifexp.ui.components.ActualTimeDialog
import com.example.lifexp.ui.components.Entrance
import com.example.lifexp.ui.components.ScreenHeader
import com.example.lifexp.ui.components.StatusSheet
import com.example.lifexp.ui.components.TaskCard
import com.example.lifexp.ui.components.TaskEditorSheet
import com.example.lifexp.ui.components.XPCard
import com.example.lifexp.ui.theme.xp
import com.example.lifexp.ui.util.dayLabel
import com.example.lifexp.ui.util.formatTimeOfDay
import com.example.lifexp.ui.util.todayEpochDay
import com.example.lifexp.ui.viewmodel.CalendarViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class CalMode(val label: String) { DAY("Day"), WEEK("Week"), MONTH("Month") }

@Composable
fun CalendarScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val all by viewModel.tasks.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf(todayEpochDay()) }
    var modeOrdinal by rememberSaveable { mutableStateOf(CalMode.MONTH.ordinal) }
    var completing by remember { mutableStateOf<TaskItem?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    val mode = CalMode.entries[modeOrdinal]
    val today = todayEpochDay()
    val date = LocalDate.ofEpochDay(selected)
    val byDay = remember(all) { all.groupBy { it.task.dueEpochDay } }

    val onToggle: (TaskItem) -> Unit = { item -> completing = item }

    Column(modifier.fillMaxSize()) {
        ScreenHeader("Calendar", onBack = onBack)

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalMode.entries.forEach { m ->
                FilterChip(
                    selected = mode == m,
                    onClick = { modeOrdinal = m.ordinal },
                    label = { Text(m.label) }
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
            val (title, step) = when (mode) {
                CalMode.DAY -> date.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())) to 1
                CalMode.WEEK -> {
                    val start = weekStart(date)
                    val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
                    "${start.format(fmt)} – ${start.plusDays(6).format(fmt)}" to 7
                }
                CalMode.MONTH -> date.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())) to 0
            }
            Entrance(0, Modifier.fillMaxWidth()) {
                Navigator(
                    title = title,
                    onPrev = {
                        selected = if (mode == CalMode.MONTH) date.minusMonths(1).toEpochDay() else selected - step
                    },
                    onNext = {
                        selected = if (mode == CalMode.MONTH) date.plusMonths(1).toEpochDay() else selected + step
                    },
                    onToday = { selected = today }
                )
            }

            Entrance(1, Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showAdd = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Text(
                        "Add task for ${dayLabel(selected)}",
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }

            // Switching Day / Week / Month cross-fades with a small upward slide.
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    (fadeIn(tween(260)) + slideInVertically(tween(300)) { it / 14 }) togetherWith
                        fadeOut(tween(120))
                },
                label = "calMode"
            ) { m ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (m) {
                CalMode.MONTH -> {
                    MonthGrid(
                        month = YearMonth.from(date),
                        selected = selected,
                        today = today,
                        byDay = byDay,
                        onSelect = { selected = it }
                    )
                    DayTasks(selected, byDay[selected].orEmpty(), onToggle)
                    UpcomingCard(all, today)
                }
                CalMode.WEEK -> {
                    val start = weekStart(date)
                    repeat(7) { i ->
                        val d = start.plusDays(i.toLong())
                        Entrance(i, Modifier.fillMaxWidth()) {
                            WeekDayCard(
                                date = d,
                                items = byDay[d.toEpochDay()].orEmpty(),
                                isToday = d.toEpochDay() == today,
                                onClick = {
                                    selected = d.toEpochDay()
                                    modeOrdinal = CalMode.DAY.ordinal
                                },
                                onToggle = onToggle
                            )
                        }
                    }
                }
                CalMode.DAY -> DayTimeline(byDay[selected].orEmpty(), onToggle)
            }
            }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    completing?.let { current ->
        StatusSheet(
            task = current.task,
            onSelect = { status, actual -> viewModel.setStatus(current.task, status, actual) },
            onDismiss = { completing = null }
        )
    }
    if (showAdd) {
        TaskEditorSheet(
            initial = null,
            defaultDay = selected,
            onDismiss = { showAdd = false },
            onSave = { task, subtasks ->
                viewModel.save(task, subtasks)
                showAdd = false
            }
        )
    }
}

private fun weekStart(date: LocalDate): LocalDate = date.minusDays((date.dayOfWeek.value - 1).toLong())

@Composable
private fun Navigator(title: String, onPrev: () -> Unit, onNext: () -> Unit, onToday: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrev) { Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous") }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onToday) { Text("Today") }
        IconButton(onClick = onNext) { Icon(Icons.Rounded.ChevronRight, contentDescription = "Next") }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    selected: Long,
    today: Long,
    byDay: Map<Long, List<TaskItem>>,
    onSelect: (Long) -> Unit
) {
    val firstOffset = month.atDay(1).dayOfWeek.value - 1
    val daysInMonth = month.lengthOfMonth()
    val rows = (firstOffset + daysInMonth + 6) / 7
    val primary = MaterialTheme.colorScheme.primary

    XPCard(modifier = Modifier.fillMaxWidth()) {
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
                    if (dayNum !in 1..daysInMonth) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        val epochDay = month.atDay(dayNum).toEpochDay()
                        val items = byDay[epochDay].orEmpty()
                        val isSelected = epochDay == selected
                        val cellBg by animateColorAsState(
                            targetValue = if (isSelected) primary else Color.Transparent,
                            animationSpec = tween(250),
                            label = "cellBg"
                        )
                        val cellScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.08f else 1f,
                            animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
                            label = "cellScale"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.85f)
                                .padding(2.dp)
                                .graphicsLayer {
                                    scaleX = cellScale
                                    scaleY = cellScale
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(cellBg)
                                .then(
                                    if (epochDay == today && !isSelected)
                                        Modifier.border(1.5.dp, primary, RoundedCornerShape(12.dp))
                                    else Modifier
                                )
                                .clickable { onSelect(epochDay) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                dayNum.toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                if (items.any { it.task.status == TaskStatus.COMPLETED }) Dot(MaterialTheme.xp.success, isSelected)
                                if (items.any { it.task.status == TaskStatus.MISSED }) Dot(MaterialTheme.xp.danger, isSelected)
                                if (items.any {
                                        it.task.status == TaskStatus.PENDING ||
                                            it.task.status == TaskStatus.IN_PROGRESS
                                    }
                                ) Dot(primary, isSelected)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendItem(MaterialTheme.xp.success, "Completed")
            LegendItem(MaterialTheme.xp.danger, "Missed")
            LegendItem(primary, "Pending")
        }
    }
}

@Composable
private fun Dot(color: Color, onPrimary: Boolean) {
    Box(
        Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(if (onPrimary) Color.White else color)
    )
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
    }
}

@Composable
private fun DayTasks(day: Long, items: List<TaskItem>, onToggle: (TaskItem) -> Unit) {
    Text(
        "${dayLabel(day)} · ${items.size} ${if (items.size == 1) "task" else "tasks"}",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
    if (items.isEmpty()) {
        Text(
            "Nothing planned for this day.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        items.sortedBy { it.task.dueTimeMinutes ?: -1 }.forEachIndexed { i, item ->
            key(item.task.id) {
                Entrance(i, Modifier.fillMaxWidth()) {
                    TaskCard(item = item, modifier = Modifier.fillMaxWidth(), onToggle = { onToggle(item) })
                }
            }
        }
    }
}

@Composable
private fun UpcomingCard(all: List<TaskItem>, today: Long) {
    val upcoming = all
        .filter { it.task.status == TaskStatus.PENDING && it.task.dueEpochDay >= today }
        .sortedWith(compareBy({ it.task.dueEpochDay }, { it.task.dueTimeMinutes ?: -1 }))
        .take(5)
    if (upcoming.isEmpty()) return
    XPCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            "Upcoming",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        upcoming.forEach { item ->
            Row(
                modifier = Modifier.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    item.task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                val whenText = buildString {
                    append(dayLabel(item.task.dueEpochDay))
                    item.task.dueTimeMinutes?.let { append(" · ${formatTimeOfDay(it)}") }
                }
                Text(
                    whenText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WeekDayCard(
    date: LocalDate,
    items: List<TaskItem>,
    isToday: Boolean,
    onClick: () -> Unit,
    onToggle: (TaskItem) -> Unit
) {
    XPCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())),
                style = MaterialTheme.typography.titleMedium,
                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            val done = items.count { it.task.status == TaskStatus.COMPLETED }
            if (items.isNotEmpty()) {
                Text(
                    "$done/${items.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (items.isEmpty()) {
            Text(
                "Free day",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Spacer(Modifier.height(6.dp))
            items.sortedBy { it.task.dueTimeMinutes ?: -1 }.forEach { item ->
                CompactTaskRow(item, onToggle)
            }
        }
    }
}

@Composable
private fun CompactTaskRow(item: TaskItem, onToggle: (TaskItem) -> Unit) {
    val status = item.task.status
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedContent(
            targetState = status,
            transitionSpec = {
                (scaleIn(
                    spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
                    initialScale = 0.3f
                ) + fadeIn(tween(120))) togetherWith
                    (scaleOut(tween(120), targetScale = 0.3f) + fadeOut(tween(120)))
            },
            label = "compactStatus",
            modifier = Modifier
                .size(22.dp)
                .clickable { onToggle(item) }
        ) { s ->
            Icon(
                imageVector = when (s) {
                    TaskStatus.COMPLETED -> Icons.Rounded.CheckCircle
                    TaskStatus.MISSED -> Icons.Rounded.Cancel
                    TaskStatus.IN_PROGRESS -> Icons.Rounded.PlayCircle
                    TaskStatus.PENDING -> Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = "Toggle ${item.task.title}",
                tint = when (s) {
                    TaskStatus.COMPLETED -> MaterialTheme.xp.success
                    TaskStatus.MISSED -> MaterialTheme.xp.danger
                    TaskStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary
                    TaskStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            item.task.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp)
        )
        item.task.dueTimeMinutes?.let {
            Text(
                formatTimeOfDay(it),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Day view: untimed tasks first, then a time-ordered timeline. */
@Composable
private fun DayTimeline(items: List<TaskItem>, onToggle: (TaskItem) -> Unit) {
    if (items.isEmpty()) {
        XPCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                "Nothing planned for this day.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val (untimed, timed) = items.partition { it.task.dueTimeMinutes == null }
    if (untimed.isNotEmpty()) {
        Entrance(0, Modifier.fillMaxWidth()) {
            TimelineRow("All day") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    untimed.forEach { TaskCard(it, onToggle = { onToggle(it) }, modifier = Modifier.fillMaxWidth()) }
                }
            }
        }
    }
    timed.sortedBy { it.task.dueTimeMinutes }.forEachIndexed { i, item ->
        key(item.task.id) {
            Entrance(i + 1, Modifier.fillMaxWidth()) {
                TimelineRow(formatTimeOfDay(item.task.dueTimeMinutes ?: 0)) {
                    TaskCard(item, onToggle = { onToggle(item) }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun TimelineRow(label: String, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .width(64.dp)
                .padding(top = 18.dp)
        )
        Box(Modifier.weight(1f)) { content() }
    }
}
