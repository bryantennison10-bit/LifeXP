package com.example.lifexp.ui.screens

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import com.example.lifexp.data.model.Priority
import com.example.lifexp.data.model.Recurrence
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import com.example.lifexp.ui.components.DayPickerDialog
import com.example.lifexp.ui.viewmodel.TaskFilter
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lifexp.data.HomeSection
import com.example.lifexp.data.local.TaskEntity
import com.example.lifexp.data.model.TaskItem
import com.example.lifexp.data.model.TaskStatus
import com.example.lifexp.ui.components.PriorityBadge
import com.example.lifexp.ui.AppViewModelProvider
import com.example.lifexp.ui.components.AppDialog
import androidx.compose.ui.text.style.TextAlign
import com.example.lifexp.ui.components.Entrance
import com.example.lifexp.ui.components.StatusSheet
import com.example.lifexp.ui.components.TaskCard
import com.example.lifexp.ui.components.TaskEditorSheet
import com.example.lifexp.ui.components.XPCard
import com.example.lifexp.ui.components.animateCount
import com.example.lifexp.ui.components.animateGrow
import com.example.lifexp.ui.theme.xp
import com.example.lifexp.ui.util.dayLabel
import com.example.lifexp.ui.util.formatTimeOfDay
import com.example.lifexp.ui.util.greetingForNow
import com.example.lifexp.ui.util.todayEpochDay
import com.example.lifexp.ui.viewmodel.HomeUiState
import com.example.lifexp.ui.viewmodel.HomeViewModel

private val Quotes = listOf(
    "Small steps every day lead to big results.",
    "Discipline is choosing what you want most over what you want now.",
    "Don't count the days. Make the days count.",
    "Progress, not perfection.",
    "Your future self is watching. Make them proud.",
    "Start where you are. Use what you have. Do what you can.",
    "Consistency beats intensity."
)

@Composable
fun HomeScreen(
    onOpenCalendar: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showEditor by remember { mutableStateOf(false) }
    var statusFor by remember { mutableStateOf<TaskEntity?>(null) }
    val hidden = state.hiddenSections
    val allItems by viewModel.allItems.collectAsStateWithLifecycle()
    val itemById = allItems.associateBy { it.task.id }
    var filter by rememberSaveable { mutableStateOf(TaskFilter.TODAY) }
    var editing by remember { mutableStateOf<TaskItem?>(null) }
    var rescheduling by remember { mutableStateOf<TaskEntity?>(null) }

    Box(modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Entrance(0, Modifier.fillMaxWidth()) {
            HomeHeader(
                name = state.userName,
                avatar = state.avatar,
                level = state.level.level,
                onOpenCalendar = onOpenCalendar,
                onOpenProfile = onOpenProfile
            )
        }

        // Shows only while something is stopping reminders from arriving on time.
        ReminderPermissionCard()

        // Level, XP, today's progress and the daily quote live together in one compact hero card.
        Entrance(1, Modifier.fillMaxWidth()) {
            HeroCard(
                state,
                showQuote = HomeSection.QUOTE.id !in hidden,
                showStats = HomeSection.STATS.id !in hidden
            )
        }

        // ---- task filters: all task management happens on Home ----
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf(TaskFilter.TODAY, TaskFilter.UPCOMING, TaskFilter.ALL, TaskFilter.DONE, TaskFilter.MISSED)) { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label) }
                )
            }
        }

        if (filter == TaskFilter.TODAY) {
        // ---- today's missions: the main thing, so it comes right after the hero ----
        // Everything below the hero is ordered by how often it is used: missions, then the focus
        // shortcut, then what is coming up, and the summary tiles last (the hero already shows score).
        // Productive order: what is running now, then what is due soonest (high priority first
        // when times tie), then missed and finished ones at the bottom.
        val missions = state.todayTasks.sortedWith(
            compareBy<TaskEntity>(
                { missionRank(it.status) },
                { it.dueTimeMinutes ?: Int.MAX_VALUE },
                { -it.priority.ordinal }
            )
        )
        val next = missions.firstOrNull {
            it.status == TaskStatus.IN_PROGRESS || it.status == TaskStatus.PENDING
        }
        // The spotlight card shows the next task, so the list below holds the rest.
        val listed = if (next == null) missions else missions.filter { it.id != next.id }
        val after = 7 + minOf(listed.size, 6)
        if (next != null) {
            Entrance(3, Modifier.fillMaxWidth()) {
                NextUpCard(
                    task = next,
                    onEdit = { editing = itemById[next.id] },
                    onStart = { viewModel.start(next) },
                    onFinish = { statusFor = next },
                    onDelay = { minutes -> viewModel.delay(next, minutes) },
                    onCancel = { viewModel.cancel(next) }
                )
            }
        } else if (missions.isNotEmpty()) {
            Entrance(3, Modifier.fillMaxWidth()) {
                XPCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "All missions done for today. Nice work! 🎉",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.xp.success
                    )
                }
            }
        }
        Entrance(4, Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Today's missions", Modifier.weight(1f))
                if (state.todayTasks.isNotEmpty()) {
                    Text(
                        "${state.done}/${state.todayTasks.size} done",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        if (state.todayTasks.isEmpty()) {
            Entrance(5, Modifier.fillMaxWidth()) {
                XPCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No missions yet. Add your first task and start earning XP!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { showEditor = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.padding(start = 6.dp))
                        Text("Add Task")
                    }
                }
            }
        } else {
            listed.forEachIndexed { i, task ->
                // key(task.id): a task that changes status or moves keeps its state and doesn't replay.
                key(task.id) {
                    Entrance(5 + minOf(i, 5), Modifier.fillMaxWidth()) {
                        val item = itemById[task.id] ?: TaskItem(task, emptyList())
                        HomeTaskCard(
                            item = item,
                            viewModel = viewModel,
                            onStatus = { statusFor = task },
                            onEdit = { editing = itemById[task.id] },
                            onPickDate = { rescheduling = task }
                        )
                    }
                }
            }
        }
        } else {
            val today = todayEpochDay()
            val filtered = allItems.filter {
                when (filter) {
                    TaskFilter.UPCOMING -> it.task.dueEpochDay > today && it.task.status == TaskStatus.PENDING
                    TaskFilter.DONE -> it.task.status == TaskStatus.COMPLETED
                    TaskFilter.MISSED -> it.task.status == TaskStatus.MISSED
                    else -> true
                }
            }
            if (filtered.isEmpty()) {
                XPCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No tasks here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            filtered.forEach { item ->
                key(item.task.id) {
                    HomeTaskCard(
                        item = item,
                        viewModel = viewModel,
                        onStatus = { statusFor = item.task },
                        onEdit = { editing = item },
                        onPickDate = { rescheduling = item.task },
                        showDay = true
                    )
                }
            }
        }

        // Room so the floating button never covers the last card.
        Spacer(Modifier.height(80.dp))
    }

        ExtendedFloatingActionButton(
            onClick = { showEditor = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("New task") }
        )
    }

    statusFor?.let { current ->
        StatusSheet(
            task = current,
            onSelect = { status, actual -> viewModel.setStatus(current, status, actual) },
            onDismiss = { statusFor = null }
        )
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

    rescheduling?.let { current ->
        DayPickerDialog(
            initialDay = maxOf(current.dueEpochDay, todayEpochDay()),
            onPick = { viewModel.reschedule(current, it) },
            onDismiss = { rescheduling = null }
        )
    }
}

/** A task card with its menu. [showDay] adds the date, for lists that span several days. */
@Composable
private fun HomeTaskCard(
    item: TaskItem,
    viewModel: HomeViewModel,
    onStatus: () -> Unit,
    onEdit: () -> Unit,
    onPickDate: () -> Unit,
    showDay: Boolean = false
) {
    val task = item.task
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (showDay) {
            Text(
                dayLabel(task.dueEpochDay),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        TaskCard(
            item = item,
            modifier = Modifier.fillMaxWidth(),
            onToggle = onStatus,
            onClick = onEdit,
            onStart = { viewModel.start(task) },
            menu = {
                TaskMenu(
                    item = item,
                    onEdit = onEdit,
                    onStart = { viewModel.start(task) },
                    onPause = { viewModel.pause(task) },
                    onTomorrow = { viewModel.reschedule(task, todayEpochDay() + 1) },
                    onPickDate = onPickDate,
                    onDelete = { viewModel.delete(task) }
                )
            }
        )
    }
}

/** Asks for whatever is missing for reminders: notifications first, then exact alarms. */
@Composable
private fun ReminderPermissionCard() {
    val context = LocalContext.current
    var notificationsOn by remember { mutableStateOf(true) }
    var exactOn by remember { mutableStateOf(true) }

    // Checked again on every return to the app, so the card goes away after the user allows it.
    LifecycleResumeEffect(Unit) {
        notificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled()
        exactOn = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        onPauseOrDispose { }
    }

    if (notificationsOn && exactOn) return

    XPCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (!notificationsOn) "Notifications are off" else "Reminders may be late",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    if (!notificationsOn) "Turn them on to get task reminders."
                    else "Allow alarms so reminders arrive on time.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Button(onClick = { openReminderSettings(context, notificationsOn) }) {
                Text(if (!notificationsOn) "Turn on" else "Allow")
            }
        }
    }
}

private fun openReminderSettings(context: Context, notificationsOn: Boolean) {
    val intent = if (notificationsOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
    } else {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    context.startActivity(intent)
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    )
}

@Composable
private fun HomeHeader(
    name: String,
    avatar: String,
    level: Int,
    onOpenCalendar: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val xp = MaterialTheme.xp
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(xp.gradientStart, xp.gradientEnd)))
                .clickable(onClick = onOpenProfile),
            contentAlignment = Alignment.Center
        ) {
            if (avatar.isNotBlank()) {
                Text(avatar, fontSize = 24.sp)
            } else {
                // No emoji picked: show the first letter of the user's name.
                Text(
                    name.trim().firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        // Compact two-line greeting so the header stays one slim row.
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                greetingForNow(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                "${name.trim().substringBefore(' ')} 👋",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        // Level lives in the profile corner; tap it (or the avatar) to open the profile.
        Text(
            "Lv $level",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Brush.linearGradient(listOf(xp.gradientStart, xp.gradientEnd)))
                .clickable(onClick = onOpenProfile)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
        IconButton(onClick = onOpenCalendar) {
            Icon(Icons.Rounded.CalendarMonth, contentDescription = "Calendar", tint = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** Level + XP text with the progress rings right beside it, on a bold gradient card. */
@Composable
private fun HeroCard(state: HomeUiState, showQuote: Boolean, showStats: Boolean) {
    val info = state.level
    val xp = MaterialTheme.xp
    val onHero = MaterialTheme.colorScheme.onPrimary

    // Rings sweep in from empty the first time, then glide whenever the values change.
    val taskFraction by animateGrow(state.scorePercent / 100f, label = "taskRing")
    val xpFraction by animateGrow(
        target = if (info.xpForNext == 0) 0f else info.xpIntoLevel.toFloat() / info.xpForNext,
        delayMillis = 200,
        label = "xpRing"
    )
    val scoreShown = animateCount(state.scorePercent)
    val xpShown = animateCount(info.xpIntoLevel)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(xp.gradientStart, xp.gradientEnd)))
            .padding(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 11.dp.toPx()
                        val gap = 6.dp.toPx()
                        fun ring(inset: Float, color: Color, fraction: Float) {
                            val diameter = size.minDimension - inset * 2 - stroke
                            val topLeft = Offset(inset + stroke / 2, inset + stroke / 2)
                            val arcSize = Size(diameter, diameter)
                            drawArc(
                                color = onHero.copy(alpha = 0.22f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                            if (fraction > 0f) {
                                drawArc(
                                    color = color,
                                    startAngle = -90f,
                                    sweepAngle = 360f * fraction,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                            }
                        }
                        ring(0f, onHero, taskFraction.coerceIn(0f, 1f))
                        ring(stroke + gap, onHero.copy(alpha = 0.6f), xpFraction.coerceIn(0f, 1f))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "$scoreShown%",
                            style = MaterialTheme.typography.titleMedium,
                            color = onHero
                        )
                        Text(
                            "today",
                            style = MaterialTheme.typography.labelMedium,
                            color = onHero.copy(alpha = 0.8f)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp)
                ) {
                    // Today's numbers sit beside the rings; the level itself is in the header chip.
                    if (showStats) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            HeroStat(animateCount(state.done).toString(), "Done")
                            HeroStat(animateCount(state.pending).toString(), "Left")
                            HeroStat("$scoreShown%", "Score")
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        "%,d / %,d XP".format(xpShown, info.xpForNext),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onHero.copy(alpha = 0.85f)
                    )
                }
            }
            if (showQuote) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "“${Quotes[(todayEpochDay() % Quotes.size).toInt()]}”",
                    style = MaterialTheme.typography.labelMedium,
                    color = onHero.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** One number with its label, on the gradient card. */
@Composable
private fun RowScope.HeroStat(value: String, label: String) {
    val onHero = MaterialTheme.colorScheme.onPrimary
    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = onHero, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelMedium, color = onHero.copy(alpha = 0.8f), maxLines = 1)
    }
}

@Composable
private fun FocusCard(onClick: () -> Unit) {
    XPCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(
                    "Start a focus session",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Pick 15 to 60 minutes and get in the zone.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun missionRank(status: TaskStatus): Int = when (status) {
    TaskStatus.IN_PROGRESS -> 0
    TaskStatus.PENDING -> 1
    TaskStatus.MISSED -> 2
    TaskStatus.COMPLETED -> 3
}

/** Spotlight for the one task to do now, with Start, Delay and Cancel. */
@Composable
private fun NextUpCard(
    task: TaskEntity,
    onEdit: () -> Unit,
    onStart: () -> Unit,
    onFinish: () -> Unit,
    onDelay: (Int) -> Unit,
    onCancel: () -> Unit
) {
    val running = task.status == TaskStatus.IN_PROGRESS
    var delayMenu by remember(task.id) { mutableStateOf(false) }
    var confirmCancel by remember(task.id) { mutableStateOf(false) }
    val buttonPadding = PaddingValues(horizontal = 8.dp)

    XPCard(modifier = Modifier.fillMaxWidth(), onClick = onEdit) {
        Text(
            if (running) "IN PROGRESS NOW" else "UP NEXT",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            task.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PriorityBadge(task.priority)
            Text(
                "+${task.priority.xp} XP",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.xp.gold
            )
            task.dueTimeMinutes?.let {
                Text(
                    formatTimeOfDay(it),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = if (running) onFinish else onStart,
                modifier = Modifier.weight(1f),
                contentPadding = buttonPadding
            ) {
                Icon(if (running) Icons.Rounded.Check else Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(if (running) "Finish" else "Start", maxLines = 1)
            }
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { delayMenu = true },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = buttonPadding
                ) {
                    Text("Delay", maxLines = 1)
                }
                DropdownMenu(expanded = delayMenu, onDismissRequest = { delayMenu = false }) {
                    listOf(15 to "15 min", 30 to "30 min", 60 to "1 hour", 24 * 60 to "Tomorrow")
                        .forEach { (minutes, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    delayMenu = false
                                    onDelay(minutes)
                                }
                            )
                        }
                }
            }
            TextButton(
                onClick = { confirmCancel = true },
                modifier = Modifier.weight(1f),
                contentPadding = buttonPadding
            ) {
                Text("Cancel", maxLines = 1, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (confirmCancel) {
        AppDialog(
            onDismissRequest = { confirmCancel = false },
            emoji = "🗑️",
            title = "Cancel this task?",
            confirmLabel = "Remove",
            onConfirm = {
                confirmCancel = false
                onCancel()
            },
            dismissLabel = "Keep",
            destructive = true
        ) {
            Text(
                if (task.recurrence == Recurrence.NONE) "“${task.title}” will be removed."
                else "Only this “${task.title}” is removed. It will repeat next time.",
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun RowScope.StatTile(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color
) {
    // Compact tile: icon and number on one row, a one-line label underneath.
    XPCard(modifier = Modifier.weight(1f)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
