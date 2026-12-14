package com.example.lifexp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lifexp.data.model.TaskItem
import com.example.lifexp.data.model.TaskStatus
import com.example.lifexp.ui.AppViewModelProvider
import com.example.lifexp.ui.components.ActualTimeDialog
import com.example.lifexp.ui.components.DayPickerDialog
import com.example.lifexp.ui.components.Entrance
import com.example.lifexp.ui.components.animateGrow
import com.example.lifexp.ui.components.ScreenHeader
import com.example.lifexp.ui.components.StatusSheet
import com.example.lifexp.ui.components.TaskCard
import com.example.lifexp.ui.components.TaskEditorSheet
import com.example.lifexp.ui.components.XPCard
import com.example.lifexp.ui.util.todayEpochDay
import com.example.lifexp.ui.viewmodel.TaskFilter
import com.example.lifexp.ui.viewmodel.TasksViewModel

@Composable
fun TasksScreen(
    modifier: Modifier = Modifier,
    viewModel: TasksViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val taskItems by viewModel.items.collectAsStateWithLifecycle()
    val filter by viewModel.selectedFilter.collectAsStateWithLifecycle()

    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TaskItem?>(null) }
    var statusFor by remember { mutableStateOf<TaskItem?>(null) }
    var rescheduling by remember { mutableStateOf<TaskItem?>(null) }

    // On Today, open missions come first (in progress, then pending by time); finished ones sink.
    val shown = if (filter == TaskFilter.TODAY) {
        taskItems.sortedWith(
            compareBy<TaskItem>(
                {
                    when (it.task.status) {
                        TaskStatus.IN_PROGRESS -> 0
                        TaskStatus.PENDING -> 1
                        TaskStatus.MISSED -> 2
                        TaskStatus.COMPLETED -> 3
                    }
                },
                { it.task.dueTimeMinutes ?: Int.MAX_VALUE }
            )
        )
    } else {
        taskItems
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Tasks")

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Today's and running tasks already live on Home, so they get no chip here.
                items(listOf(TaskFilter.UPCOMING, TaskFilter.ALL, TaskFilter.DONE, TaskFilter.MISSED)) { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { viewModel.selectFilter(f) },
                        label = { Text(f.label) },
                        shape = RoundedCornerShape(50),
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            if (shown.isEmpty()) {
                EmptyTasks(filter)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (filter == TaskFilter.TODAY) {
                        item(key = "summary") {
                            Entrance(0, Modifier.fillMaxWidth().animateItem()) { TodaySummary(shown) }
                        }
                    }
                    // Entrance delay only for the first few; cards scrolled into view appear straight away.
                    itemsIndexed(shown, key = { _, it -> it.task.id }) { index, item ->
                        Entrance(
                            index = if (index < 8) index + 1 else 0,
                            modifier = Modifier.fillMaxWidth().animateItem()
                        ) {
                            TaskCard(
                                item = item,
                                modifier = Modifier.fillMaxWidth(),
                                onToggle = { statusFor = item },
                                onClick = { editing = item },
                                onStart = { viewModel.start(item.task) },
                                menu = {
                                    TaskMenu(
                                        item = item,
                                        onEdit = { editing = item },
                                        onStart = { viewModel.start(item.task) },
                                        onPause = { viewModel.pause(item.task) },
                                        onTomorrow = { viewModel.reschedule(item.task, todayEpochDay() + 1) },
                                        onPickDate = { rescheduling = item },
                                        onDelete = { viewModel.delete(item.task) }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        Entrance(
            index = 3,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            ExtendedFloatingActionButton(
                onClick = { showEditor = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New task") }
            )
        }
    }

    if (showEditor) {
        TaskEditorSheet(
            initial = null,
            defaultDay = if (filter == TaskFilter.UPCOMING) todayEpochDay() + 1 else todayEpochDay(),
            onDismiss = { showEditor = false },
            onSave = { task, subs ->
                viewModel.save(task, subs)
                showEditor = false
            }
        )
    }

    editing?.let { current ->
        TaskEditorSheet(
            initial = current,
            defaultDay = current.task.dueEpochDay,
            onDismiss = { editing = null },
            onSave = { task, subs ->
                viewModel.save(task, subs)
                editing = null
            },
            onDelete = { task ->
                viewModel.delete(task)
                editing = null
            }
        )
    }

    statusFor?.let { current ->
        StatusSheet(
            task = current.task,
            onSelect = { status, actual -> viewModel.setStatus(current.task, status, actual) },
            onDismiss = { statusFor = null }
        )
    }

    rescheduling?.let { current ->
        DayPickerDialog(
            initialDay = maxOf(current.task.dueEpochDay, todayEpochDay()),
            onPick = { viewModel.reschedule(current.task, it) },
            onDismiss = { rescheduling = null }
        )
    }
}

/** Progress for today's list: done count, a bar, and how much XP is still up for grabs. */
@Composable
private fun TodaySummary(items: List<TaskItem>) {
    val total = items.size
    val done = items.count { it.task.status == TaskStatus.COMPLETED }
    val xpLeft = items
        .filter { it.task.status == TaskStatus.PENDING || it.task.status == TaskStatus.IN_PROGRESS }
        .sumOf { it.task.priority.xp }
    val barProgress by animateGrow(if (total == 0) 0f else done.toFloat() / total, label = "todayBar")

    XPCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Today's progress",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    if (xpLeft > 0) "$xpLeft XP still up for grabs" else "All clear. Nice work! 🎉",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "$done/$total",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { barProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
internal fun TaskMenu(
    item: TaskItem,
    onEdit: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onTomorrow: () -> Unit,
    onPickDate: () -> Unit,
    onDelete: () -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "More")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Edit") }, onClick = { open = false; onEdit() })
            if (item.task.status == TaskStatus.PENDING) {
                DropdownMenuItem(text = { Text("Start (mark in progress)") }, onClick = { open = false; onStart() })
            }
            if (item.task.status == TaskStatus.IN_PROGRESS) {
                DropdownMenuItem(text = { Text("Back to pending") }, onClick = { open = false; onPause() })
            }
            if (item.task.status != TaskStatus.COMPLETED) {
                DropdownMenuItem(
                    text = { Text("Reschedule to tomorrow") },
                    onClick = { open = false; onTomorrow() }
                )
                DropdownMenuItem(
                    text = { Text("Pick another date…") },
                    onClick = { open = false; onPickDate() }
                )
            }
            DropdownMenuItem(text = { Text("Delete") }, onClick = { open = false; onDelete() })
        }
    }
}

@Composable
private fun EmptyTasks(filter: TaskFilter) {
    val message = when (filter) {
        TaskFilter.TODAY -> "Nothing planned for today.\nTap New task to add your first mission."
        TaskFilter.IN_PROGRESS -> "Nothing in progress.\nTap ▶ Start on a task to begin."
        TaskFilter.UPCOMING -> "No upcoming tasks."
        TaskFilter.DONE -> "Completed tasks will show up here."
        TaskFilter.MISSED -> "No missed tasks. Keep it up! 🔥"
        TaskFilter.ALL -> "No tasks yet.\nTap New task to get started."
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Entrance(0) {
            Icon(
                Icons.Rounded.TaskAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Entrance(1) {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
