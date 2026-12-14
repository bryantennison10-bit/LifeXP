package com.example.lifexp.ui.screens

import android.content.pm.ApplicationInfo
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lifexp.LifeXPApplication
import com.example.lifexp.data.HomeSection
import com.example.lifexp.data.SampleData
import com.example.lifexp.data.model.Badge
import com.example.lifexp.ui.AppViewModelProvider
import com.example.lifexp.ui.components.AppDialog
import com.example.lifexp.ui.components.Entrance
import com.example.lifexp.ui.components.ScreenHeader
import com.example.lifexp.ui.components.animateCount
import com.example.lifexp.ui.components.animateGrow
import com.example.lifexp.ui.components.XPCard
import com.example.lifexp.ui.theme.AppAccent
import com.example.lifexp.ui.theme.xp
import com.example.lifexp.ui.util.formatDuration
import com.example.lifexp.ui.util.formatTimeOfDay
import com.example.lifexp.ui.viewmodel.ProfileUiState
import com.example.lifexp.ui.viewmodel.ProfileViewModel
import kotlinx.coroutines.launch

private val AvatarChoices = listOf(
    "😎", "🔥", "🚀", "⚡", "🦁", "🐯", "🦊", "🐼",
    "👑", "🎯", "🧠", "💪", "🌟", "🎧", "🦄", "🐉"
)

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editingName by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var devAction by remember { mutableStateOf<String?>(null) }
    val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    Column(modifier.fillMaxSize()) {
        ScreenHeader("My Profile", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---- identity + level ring, side by side ----
            Entrance(0, Modifier.fillMaxWidth()) {
                IdentityCard(state = state, onEditName = { editingName = true })
            }

            // ---- avatar ----
            Entrance(1, Modifier.fillMaxWidth()) {
            XPCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Avatar",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Pick an icon that feels like you.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // first option = use my initial (empty avatar)
                    AvatarOption(
                        label = state.name.firstOrNull()?.uppercase() ?: "?",
                        selected = state.avatar.isBlank(),
                        onClick = { viewModel.setAvatar("") }
                    )
                    AvatarChoices.forEach { emoji ->
                        AvatarOption(
                            label = emoji,
                            selected = state.avatar == emoji,
                            onClick = { viewModel.setAvatar(emoji) }
                        )
                    }
                }
            }
            }

            // ---- lifetime stats ----
            Entrance(2, Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatBox("Tasks done", animateCount(state.tasksCompleted).toString(), Modifier.weight(1f))
                    StatBox("Focus time", formatDuration(state.focusMinutes), Modifier.weight(1f))
                }
            }
            Entrance(3, Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatBox("Best streak", "${animateCount(state.bestStreak)} days", Modifier.weight(1f))
                    StatBox("Journal entries", animateCount(state.journalEntries).toString(), Modifier.weight(1f))
                }
            }

            // ---- badges (right under the stats so they are easy to find) ----
            Text(
                "Badges · ${state.unlockedCount}/${state.badges.size}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            state.badges.chunked(2).forEachIndexed { rowIndex, pair ->
                Entrance(4 + rowIndex, Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { badge ->
                            BadgeCard(badge, Modifier.weight(1f).fillMaxHeight())
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // ---- appearance ----
            Text(
                "Appearance",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            XPCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Dark mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Charcoal grey with colourful accents.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = state.darkTheme, onCheckedChange = viewModel::setDarkTheme)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Accent colour",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppAccent.entries.forEachIndexed { index, accent ->
                        AccentSwatch(
                            accent = accent,
                            dark = state.darkTheme,
                            selected = state.accentIndex == index,
                            onClick = { viewModel.setAccent(index) }
                        )
                    }
                }
            }

            // ---- home layout ----
            Text(
                "Home layout",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            XPCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Level card and today's missions always stay on top. Show or hide the rest.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HomeSection.entries.forEach { section ->
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            section.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = section.id !in state.hiddenSections,
                            onCheckedChange = { viewModel.setHomeSectionVisible(section, it) }
                        )
                    }
                }
            }

            // ---- daily reminder ----
            XPCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Daily reminder",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "A nudge to plan your day.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.dailyReminderEnabled,
                        onCheckedChange = { viewModel.setDailyReminder(it, state.dailyReminderHour) }
                    )
                }
                if (state.dailyReminderEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(7, 8, 9, 20).forEach { hour ->
                            FilterChip(
                                selected = state.dailyReminderHour == hour,
                                onClick = { viewModel.setDailyReminder(true, hour) },
                                label = { Text(formatTimeOfDay(hour * 60)) }
                            )
                        }
                    }
                }
            }

            // ---- developer tools (debug builds only) ----
            if (isDebuggable) {
                XPCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Developer tools (debug build only)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Fill the app with sample tasks, habits, journal entries and focus sessions to try every screen.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { devAction = "load" }) { Text("Load sample data") }
                        OutlinedButton(onClick = { devAction = "clear" }) { Text("Clear all data") }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    devAction?.let { action ->
        val loading = action == "load"
        AppDialog(
            onDismissRequest = { devAction = null },
            emoji = if (loading) "📦" else "🧹",
            title = if (loading) "Load sample data?" else "Clear all data?",
            confirmLabel = if (loading) "Load" else "Clear",
            destructive = true,
            onConfirm = {
                devAction = null
                val app = context.applicationContext as LifeXPApplication
                scope.launch {
                    if (loading) SampleData.load(app.database) else SampleData.clear(app.database)
                }
            }
        ) {
            Text(
                if (loading) "This replaces everything currently in the app with sample data."
                else "This permanently deletes all tasks, habits, journal entries, focus sessions and XP."
            )
        }
    }

    if (editingName) {
        var text by remember { mutableStateOf(state.name) }
        AppDialog(
            onDismissRequest = { editingName = false },
            emoji = "✏️",
            title = "Your name",
            confirmLabel = "Save",
            onConfirm = {
                viewModel.setName(text)
                editingName = false
            }
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(30) },
                label = { Text("Name") },
                singleLine = true
            )
        }
    }
}

/** Avatar wrapped in an XP ring on the left, name + level text on the right. */
@Composable
private fun IdentityCard(state: ProfileUiState, onEditName: () -> Unit) {
    val xp = MaterialTheme.xp
    val track = MaterialTheme.colorScheme.surfaceVariant
    val fraction by animateGrow(
        target = if (state.level.xpForNext == 0) 0f
        else (state.level.xpIntoLevel.toFloat() / state.level.xpForNext).coerceIn(0f, 1f),
        label = "profileRing"
    )
    val xpShown = animateCount(state.level.xpIntoLevel)
    val totalShown = animateCount(state.totalXp)

    XPCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 9.dp.toPx()
                    val diameter = size.minDimension - stroke
                    val topLeft = Offset(stroke / 2, stroke / 2)
                    val arcSize = Size(diameter, diameter)
                    drawArc(
                        color = track,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                    if (fraction > 0f) {
                        drawArc(
                            brush = Brush.sweepGradient(listOf(xp.gradientStart, xp.gradientEnd, xp.gradientStart)),
                            startAngle = -90f,
                            sweepAngle = 360f * fraction,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(xp.gradientStart, xp.gradientEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.avatar.isNotBlank()) {
                        Text(state.avatar, fontSize = 38.sp)
                    } else {
                        Text(
                            state.name.firstOrNull()?.uppercase() ?: "?",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f).padding(start = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        state.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    IconButton(onClick = onEditName, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit name", modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    "Level ${state.level.level}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "$xpShown / ${state.level.xpForNext} XP to level ${state.level.level + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "$totalShown XP total",
                    style = MaterialTheme.typography.labelMedium,
                    color = xp.gold
                )
            }
        }
    }
}

@Composable
private fun AvatarOption(label: String, selected: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "avatarScale"
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                BorderStroke(if (selected) 2.dp else 1.dp, if (selected) primary else MaterialTheme.xp.cardBorder),
                CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AccentSwatch(accent: AppAccent, dark: Boolean, selected: Boolean, onClick: () -> Unit) {
    val main = if (dark) accent.dark else accent.light
    val partner = if (dark) accent.darkPartner else accent.lightPartner
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.18f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "accentScale"
    )
    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(main, partner)))
            .border(
                BorderStroke(if (selected) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface),
                CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = accent.label,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    XPCard(modifier = modifier) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BadgeCard(badge: Badge, modifier: Modifier = Modifier) {
    val barProgress by animateGrow(
        target = if (badge.target == 0) 0f else badge.progress.toFloat() / badge.target,
        label = "badgeBar"
    )
    XPCard(modifier = modifier) {
        Text(
            badge.emoji,
            fontSize = 32.sp,
            modifier = Modifier.alpha(if (badge.unlocked) 1f else 0.35f)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            badge.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (badge.unlocked) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            badge.description,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        if (badge.unlocked) {
            Text(
                "Unlocked ✓",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.xp.success
            )
        } else {
            LinearProgressIndicator(
                progress = { barProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "${badge.progress} / ${badge.target}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
