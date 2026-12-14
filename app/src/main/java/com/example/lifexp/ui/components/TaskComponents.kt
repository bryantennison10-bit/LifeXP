package com.example.lifexp.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.lifexp.data.local.TaskEntity
import com.example.lifexp.data.model.Priority
import com.example.lifexp.data.model.TaskItem
import com.example.lifexp.data.model.TaskStatus
import com.example.lifexp.ui.theme.xp
import com.example.lifexp.ui.util.dayLabel
import com.example.lifexp.ui.util.formatDuration
import com.example.lifexp.ui.util.formatTimeOfDay
import com.example.lifexp.ui.util.millisToMinutesOfDay

@Composable
fun PriorityBadge(priority: Priority, modifier: Modifier = Modifier) {
    val color = when (priority) {
        Priority.HIGH -> MaterialTheme.xp.danger
        Priority.MEDIUM -> MaterialTheme.xp.warning
        Priority.LOW -> MaterialTheme.xp.success
    }
    Pill(priority.label, color, modifier)
}

/** Small rounded tag: tinted background, coloured text. Tappable when [onClick] is given. */
@Composable
private fun Pill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(50)
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(color.copy(alpha = 0.14f), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/**
 * Task row used on Home and Tasks. [menu] is an optional trailing slot (e.g. a ⋮ menu).
 * The title and details get the full width; priority and XP sit below as small tags, and the
 * check circle is tinted by priority so urgency is visible at a glance.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskCard(
    item: TaskItem,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onStart: (() -> Unit)? = null,
    menu: (@Composable () -> Unit)? = null
) {
    val task = item.task
    val done = task.status == TaskStatus.COMPLETED
    val missed = task.status == TaskStatus.MISSED
    val xp = MaterialTheme.xp
    val priorityColor = when (task.priority) {
        Priority.HIGH -> xp.danger
        Priority.MEDIUM -> xp.warning
        Priority.LOW -> xp.success
    }
    val checkColor = when {
        done -> xp.success
        missed -> xp.danger
        task.status == TaskStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary
        else -> priorityColor
    }
    val animatedCheckColor by animateColorAsState(checkColor, tween(350), label = "checkColor")
    val cardAlpha by animateFloatAsState(if (done) 0.72f else 1f, tween(350), label = "cardAlpha")

    XPCard(modifier = modifier.alpha(cardAlpha), onClick = onClick) {
        Row(verticalAlignment = Alignment.Top) {
            IconButton(onClick = onToggle, modifier = Modifier.size(40.dp)) {
                StatusCheck(
                    status = task.status,
                    tint = animatedCheckColor,
                    description = if (done) "Change status" else "Update status"
                )
            }
            Column(modifier = Modifier.weight(1f).padding(start = 6.dp, top = 8.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    // Tapping the heading does the same as tapping the checkbox.
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle)
                )
                val meta = metaLine(task, item)
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (missed) xp.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle)
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PriorityBadge(task.priority)
                    Pill("+${task.priority.xp} XP", xp.gold)
                    AnimatedVisibility(
                        visible = task.status == TaskStatus.PENDING && onStart != null,
                        enter = scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn(),
                        exit = scaleOut() + fadeOut()
                    ) {
                        Pill("▶ Start", MaterialTheme.colorScheme.primary, onClick = { onStart?.invoke() })
                    }
                    AnimatedVisibility(
                        visible = task.status == TaskStatus.IN_PROGRESS,
                        enter = scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn(),
                        exit = scaleOut() + fadeOut()
                    ) {
                        Pill("● In progress", MaterialTheme.colorScheme.primary)
                    }
                }
                plannedVsActual(task)?.let { text ->
                    Spacer(Modifier.height(8.dp))
                    val actual = task.actualMinutes
                    val planned = task.plannedMinutes
                    val tint = when {
                        !done || actual == null || planned == null -> MaterialTheme.colorScheme.onSurfaceVariant
                        actual <= planned -> xp.success
                        else -> xp.warning
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelMedium,
                        color = tint
                    )
                }
            }
            menu?.invoke()
        }
    }
}

/**
 * The task checkbox: a rounded square tinted with the priority colour. While a task is in progress
 * a comet ring spins around it with a ▶ inside; when it is done the square fills with the app
 * gradient and the check mark is drawn stroke by stroke. Every status change gives it a little pop.
 */
@Composable
private fun StatusCheck(status: TaskStatus, tint: Color, description: String) {
    val xp = MaterialTheme.xp
    val primary = MaterialTheme.colorScheme.primary
    val done = status == TaskStatus.COMPLETED
    val missed = status == TaskStatus.MISSED
    val running = status == TaskStatus.IN_PROGRESS
    val base = when {
        missed -> xp.danger
        running -> primary
        else -> tint
    }

    val fill by animateFloatAsState(if (done) 1f else 0f, tween(300), label = "checkFill")
    val draw by animateFloatAsState(if (done) 1f else 0f, tween(380, delayMillis = 80), label = "checkDraw")

    // Pop on every change, but not when the card first appears.
    val pop = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(status) {
        if (first) {
            first = false
        } else {
            pop.snapTo(0.72f)
            pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
        }
    }

    Box(
        modifier = Modifier
            .size(28.dp)
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 2.dp.toPx()
            val corner = CornerRadius(9.dp.toPx())
            val topLeft = Offset(stroke / 2, stroke / 2)
            val inner = Size(size.width - stroke, size.height - stroke)

            drawRoundRect(base.copy(alpha = 0.12f), topLeft, inner, corner)
            drawRoundRect(
                color = base.copy(alpha = 1f - fill),
                topLeft = topLeft,
                size = inner,
                cornerRadius = corner,
                style = Stroke(stroke)
            )
            if (fill > 0f) {
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(xp.gradientStart, xp.gradientEnd)),
                    size = size,
                    cornerRadius = corner,
                    alpha = fill
                )
            }
            if (draw > 0f) {
                val w = size.width
                val h = size.height
                val a = Offset(w * 0.26f, h * 0.52f)
                val b = Offset(w * 0.43f, h * 0.69f)
                val c = Offset(w * 0.75f, h * 0.33f)
                val firstPart = 0.34f
                val s1 = (draw / firstPart).coerceIn(0f, 1f)
                val s2 = ((draw - firstPart) / (1f - firstPart)).coerceIn(0f, 1f)
                val width = 3.dp.toPx()
                drawLine(Color.White, a, lerp(a, b, s1), width, StrokeCap.Round)
                if (s2 > 0f) drawLine(Color.White, b, lerp(b, c, s2), width, StrokeCap.Round)
            }
        }
        if (running) {
            RunningRing(primary)
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(16.dp)
            )
        }
        if (missed) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = null,
                tint = xp.danger,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/** A comet-tail ring that circles the checkbox. Only exists while a task is in progress. */
@Composable
private fun RunningRing(color: Color) {
    val spin = rememberInfiniteTransition(label = "spin")
    val angle = spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "angle"
    )
    Canvas(Modifier.fillMaxSize()) {
        val stroke = 2.5.dp.toPx()
        rotate(angle.value) {
            drawRoundRect(
                brush = Brush.sweepGradient(listOf(Color.Transparent, color)),
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = CornerRadius(9.dp.toPx()),
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
    }
}

private fun metaLine(task: TaskEntity, item: TaskItem): String {
    val parts = mutableListOf<String>()
    if (task.status == TaskStatus.MISSED) parts += "Missed ${dayLabel(task.dueEpochDay)}"
    task.dueTimeMinutes?.let { parts += formatTimeOfDay(it) }
    parts += task.category.label
    if (item.subtasks.isNotEmpty()) {
        parts += "${item.subtasks.count { it.done }}/${item.subtasks.size} subtasks"
    }
    if (task.recurrence != com.example.lifexp.data.model.Recurrence.NONE) parts += task.recurrence.label
    return parts.joinToString(" · ")
}

/** "⏱ 1h planned · 45m actual · Done 8:05 AM" — the Planned vs Actual record, kept short. */
private fun plannedVsActual(task: TaskEntity): String? {
    val done = task.status == TaskStatus.COMPLETED
    val parts = mutableListOf<String>()
    task.plannedMinutes?.let { parts += "${formatDuration(it)} planned" }
    if (done) {
        task.actualMinutes?.let { parts += "${formatDuration(it)} actual" }
        task.completedAtMillis?.let { parts += "Done ${formatTimeOfDay(millisToMinutesOfDay(it))}" }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ", prefix = "⏱ ")
}

/**
 * Tap the circle on a task to open this sheet: pick Pending, In progress or Completed and the
 * chosen one gets a check mark. Completing also asks for the actual time (optional).
 * [onSelect] is called with the new status; the sheet closes itself afterwards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusSheet(
    task: TaskEntity,
    onSelect: (TaskStatus, Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    val xp = MaterialTheme.xp
    var choice by remember { mutableStateOf(task.status) }
    var actual by remember { mutableStateOf(task.plannedMinutes?.toString().orEmpty()) }

    // A missed task can only be completed (or rescheduled from the menu).
    val options = buildList {
        if (task.status != TaskStatus.MISSED) {
            add(TaskStatus.PENDING)
            add(TaskStatus.IN_PROGRESS)
        }
        add(TaskStatus.COMPLETED)
    }
    val changed = choice != task.status
    val completing = choice == TaskStatus.COMPLETED && task.status != TaskStatus.COMPLETED
    val losesXp = task.status == TaskStatus.COMPLETED && choice != TaskStatus.COMPLETED

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Update status",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                task.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))

            options.forEach { option ->
                val (icon, title, subtitle, tint) = when (option) {
                    TaskStatus.PENDING -> StatusLook(
                        Icons.Rounded.RadioButtonUnchecked, "Pending", "Not started yet",
                        MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TaskStatus.IN_PROGRESS -> StatusLook(
                        Icons.Rounded.PlayCircle, "In progress", "Working on it right now",
                        MaterialTheme.colorScheme.primary
                    )
                    else -> StatusLook(
                        Icons.Rounded.CheckCircle, "Completed",
                        if (task.status == TaskStatus.COMPLETED) "Done and counted"
                        else "Done! Earn +${task.priority.xp} XP",
                        xp.success
                    )
                }
                StatusOption(
                    icon = icon,
                    title = title,
                    subtitle = subtitle,
                    tint = tint,
                    selected = choice == option,
                    onClick = { choice = option }
                )
            }

            if (completing) {
                OutlinedTextField(
                    value = actual,
                    onValueChange = { actual = it.filter(Char::isDigit).take(4) },
                    label = { Text("Actual time in minutes (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (losesXp) {
                Text(
                    "The ${task.xpAwarded} XP from this task will be taken back.",
                    style = MaterialTheme.typography.labelMedium,
                    color = xp.warning
                )
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    if (completing) {
                        Celebrations.fire()
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onSelect(choice, if (completing) actual.toIntOrNull()?.takeIf { it > 0 } else null)
                    onDismiss()
                },
                enabled = changed,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (completing) "Mark as complete" else "Update")
            }
        }
    }
}

private data class StatusLook(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String,
    val tint: Color
)

@Composable
private fun StatusOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .background(if (selected) tint.copy(alpha = 0.14f) else Color.Transparent, shape)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = tint)
        }
    }
}

/** Asks how long a task really took, so Planned vs Actual gets recorded. */
@Composable
fun ActualTimeDialog(
    task: TaskEntity,
    onConfirm: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(task.plannedMinutes?.toString().orEmpty()) }
    AppDialog(
        onDismissRequest = onDismiss,
        emoji = "🎉",
        title = "Nice work!",
        confirmLabel = "Save",
        onConfirm = { onConfirm(text.toIntOrNull()?.takeIf { it > 0 }) },
        dismissLabel = "Skip",
        onDismiss = { onConfirm(null) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "How many minutes did \"${task.title}\" actually take?",
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter(Char::isDigit).take(4) },
                label = { Text("Actual minutes") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
    }
}
