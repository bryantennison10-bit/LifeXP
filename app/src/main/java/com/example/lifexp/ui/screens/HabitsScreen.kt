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
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lifexp.data.model.HabitUi
import com.example.lifexp.ui.AppViewModelProvider
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.lifexp.ui.components.AppDialog
import com.example.lifexp.ui.components.Celebrations
import com.example.lifexp.ui.components.Entrance
import com.example.lifexp.ui.components.animateGrow
import com.example.lifexp.ui.components.ScreenHeader
import com.example.lifexp.ui.components.XPCard
import com.example.lifexp.ui.theme.xp
import com.example.lifexp.ui.util.todayEpochDay
import com.example.lifexp.ui.viewmodel.HabitsUiState
import com.example.lifexp.ui.viewmodel.HabitsViewModel

/** iconKey (stored in Room) -> icon. */
fun habitIcon(key: String): ImageVector = when (key) {
    "wake" -> Icons.Rounded.WbSunny
    "exercise" -> Icons.Rounded.FitnessCenter
    "read" -> Icons.Rounded.MenuBook
    "code" -> Icons.Rounded.Code
    "water" -> Icons.Rounded.WaterDrop
    "meditate" -> Icons.Rounded.SelfImprovement
    "sleep" -> Icons.Rounded.Bedtime
    else -> Icons.Rounded.Star
}

private val HabitIconKeys = listOf("wake", "exercise", "read", "code", "water", "meditate", "sleep", "star")

private val Suggestions = listOf(
    "Wake up early" to "wake",
    "Exercise" to "exercise",
    "Reading" to "read",
    "Coding" to "code",
    "Drink water" to "water",
    "Meditation" to "meditate",
    "Sleep on time" to "sleep"
)

@Composable
fun HabitsScreen(
    onOpenHabit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    val today = todayEpochDay()

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Habits")
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.items.isNotEmpty()) {
                    item { Entrance(0, Modifier.fillMaxWidth()) { WeekCard(state) } }
                } else {
                    item {
                        Text(
                            "No habits yet.\nTap + and start with something small.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 48.dp)
                        )
                    }
                }
                itemsIndexed(state.items, key = { _, it -> it.habit.id }) { index, ui ->
                    Entrance(if (index < 8) index + 1 else 0, Modifier.fillMaxWidth()) {
                        HabitCard(
                            ui = ui,
                            onToggle = {
                                if (!ui.doneToday) Celebrations.fire()
                                viewModel.setDone(ui.habit.id, today, !ui.doneToday)
                            },
                            onClick = { onOpenHabit(ui.habit.id) }
                        )
                    }
                }
            }
        }

        Entrance(
            index = 4,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add habit")
            }
        }
    }

    if (showAdd) {
        AddHabitDialog(
            onAdd = { name, icon ->
                viewModel.add(name, icon)
                showAdd = false
            },
            onDismiss = { showAdd = false }
        )
    }
}

@Composable
private fun WeekCard(state: HabitsUiState) {
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    // Bars grow in one after another the first time, then glide when today's value changes.
    val grow = animateGrow(1f, label = "weekBars")
    val fractions = state.week.map {
        animateFloatAsState(
            targetValue = it.fraction,
            animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow),
            label = "weekBar"
        )
    }
    XPCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "This week",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${state.doneToday}/${state.items.size} done today",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp)
        ) {
            val count = state.week.size
            if (count == 0) return@Canvas
            val slot = size.width / count
            val barWidth = slot * 0.5f
            val radius = CornerRadius(8.dp.toPx())
            state.week.forEachIndexed { i, bar ->
                val left = i * slot + (slot - barWidth) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = radius
                )
                val g = ((grow.value * (1f + 0.07f * count)) - i * 0.07f).coerceIn(0f, 1f)
                val h = size.height * fractions[i].value * g
                if (h > 0f) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(left, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = radius
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            state.week.forEach { bar ->
                Text(
                    bar.label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (bar.isToday) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HabitCard(ui: HabitUi, onToggle: () -> Unit, onClick: () -> Unit) {
    XPCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(habitIcon(ui.habit.iconKey), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    ui.habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    if (ui.currentStreak > 0) "🔥 ${ui.currentStreak}-day streak" else "Start your streak today",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ui.last7.forEachIndexed { i, done -> StreakDot(done = done, index = i) }
                }
            }
            val checkTint by animateColorAsState(
                targetValue = if (ui.doneToday) MaterialTheme.xp.success
                else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(350),
                label = "habitCheck"
            )
            IconButton(onClick = onToggle) {
                AnimatedContent(
                    targetState = ui.doneToday,
                    transitionSpec = {
                        (scaleIn(
                            spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
                            initialScale = 0.3f
                        ) + fadeIn(tween(120))) togetherWith
                            (scaleOut(tween(120), targetScale = 0.3f) + fadeOut(tween(120)))
                    },
                    label = "habitIcon"
                ) { done ->
                    Icon(
                        imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (done) "Undo today" else "Mark done today",
                        tint = checkTint
                    )
                }
            }
        }
    }
}

/** One of the last-7-days dots: pops in with a little stagger, and changes colour smoothly. */
@Composable
private fun StreakDot(done: Boolean, index: Int) {
    val color by animateColorAsState(
        targetValue = if (done) MaterialTheme.xp.success else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(300),
        label = "dotColor"
    )
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(150L + index * 40L)
        shown = true
    }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "dotScale"
    )
    Box(
        Modifier
            .size(10.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(color)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddHabitDialog(onAdd: (String, String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("star") }

    AppDialog(
        onDismissRequest = onDismiss,
        emoji = "🌱",
        title = "New habit",
        confirmLabel = "Add",
        confirmEnabled = name.isNotBlank(),
        onConfirm = { onAdd(name, icon) }
    ) {
            // Scrolls, so the buttons stay reachable on short screens or with the keyboard open.
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Suggestions.forEach { (label, key) ->
                        FilterChip(
                            selected = name == label,
                            onClick = { name = label; icon = key },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Icon",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitIconKeys.forEach { key ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (icon == key) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickableNoRipple { icon = key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                habitIcon(key),
                                contentDescription = key,
                                tint = if (icon == key) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(onClick = onClick))
