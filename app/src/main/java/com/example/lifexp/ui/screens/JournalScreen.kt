package com.example.lifexp.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lifexp.data.local.JournalEntryEntity
import com.example.lifexp.data.local.TaskEntity
import com.example.lifexp.data.model.TaskStatus
import com.example.lifexp.ui.AppViewModelProvider
import com.example.lifexp.ui.components.Entrance
import com.example.lifexp.ui.components.ScreenHeader
import com.example.lifexp.ui.components.XPCard
import com.example.lifexp.ui.theme.xp
import com.example.lifexp.ui.util.dayLabel
import com.example.lifexp.ui.util.formatDuration
import com.example.lifexp.ui.util.formatTimeOfDay
import com.example.lifexp.ui.util.millisToMinutesOfDay
import com.example.lifexp.ui.util.todayEpochDay
import com.example.lifexp.ui.viewmodel.JournalViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val MoodEmojis = listOf("😞", "🙁", "😐", "🙂", "🤩")
private val MoodLabels = listOf("Awful", "Bad", "Okay", "Good", "Amazing")

@Composable
fun JournalScreen(
    modifier: Modifier = Modifier,
    viewModel: JournalViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val day by viewModel.day.collectAsStateWithLifecycle()
    val rawEntry by viewModel.entry.collectAsStateWithLifecycle()
    val dayTasks by viewModel.dayTasks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val entry = rawEntry?.takeIf { it.epochDay == day }

    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()

    Column(modifier.fillMaxSize()) {
        ScreenHeader("Journal")
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Entrance(0, Modifier.fillMaxWidth()) {
                DayNavigator(
                    day = day,
                    onPrev = { viewModel.selectDay(day - 1) },
                    onNext = { viewModel.selectDay(day + 1) }
                )
            }
            Entrance(1, Modifier.fillMaxWidth()) {
                PlannedVsActualCard(day = day, tasks = dayTasks)
            }

            // Entrance sits outside key(), so saving an entry (which changes its id) doesn't replay it.
            Entrance(2, Modifier.fillMaxWidth()) {
                key(day, entry?.id) {
                    EntryEditor(
                        day = day,
                        entry = entry,
                        onSave = viewModel::save,
                        importPhotos = viewModel::importPhotos
                    )
                }
            }

            val others = history.filter { it.epochDay != day }.take(10)
            if (others.isNotEmpty()) {
                Text(
                    "Past entries",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 8.dp)
                )
                others.forEachIndexed { i, past ->
                    Entrance(3 + i, Modifier.fillMaxWidth()) {
                        PastEntryRow(past) {
                            viewModel.selectDay(past.epochDay)
                            scope.launch { scroll.animateScrollTo(0) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DayNavigator(day: Long, onPrev: () -> Unit, onNext: () -> Unit) {
    val date = LocalDate.ofEpochDay(day)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrev) { Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day") }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                dayLabel(day),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                date.format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.getDefault())),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onNext, enabled = day < todayEpochDay()) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
        }
    }
}

/** What you planned vs what actually happened on this day. */
@Composable
private fun PlannedVsActualCard(day: Long, tasks: List<TaskEntity>) {
    val sorted = tasks.sortedBy { it.dueTimeMinutes ?: Int.MAX_VALUE }
    val doneCount = sorted.count { it.status == TaskStatus.COMPLETED }
    XPCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            "Planned vs actual",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        if (sorted.isEmpty()) {
            Text(
                "No tasks were planned for this day.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@XPCard
        }
        Text(
            "$doneCount of ${sorted.size} planned tasks completed",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        sorted.forEach { t ->
            val done = t.status == TaskStatus.COMPLETED
            val past = day < todayEpochDay()
            Row(
                modifier = Modifier.padding(vertical = 4.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = when {
                        done -> Icons.Rounded.CheckCircle
                        past -> Icons.Rounded.Cancel
                        else -> Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = when {
                        done -> MaterialTheme.xp.success
                        past -> MaterialTheme.xp.danger
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
                Column(Modifier.padding(start = 10.dp)) {
                    Text(
                        t.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = comparisonLine(t, done, past),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun comparisonLine(t: TaskEntity, done: Boolean, past: Boolean): String {
    val parts = mutableListOf<String>()
    t.dueTimeMinutes?.let { parts += "Planned ${formatTimeOfDay(it)}" }
    t.plannedMinutes?.let { parts += "for ${formatDuration(it)}" }
    if (done) {
        t.completedAtMillis?.let { parts += "→ done at ${formatTimeOfDay(millisToMinutesOfDay(it))}" }
        t.actualMinutes?.let { parts += "took ${formatDuration(it)}" }
    } else {
        parts += if (past) "→ not completed" else "→ still pending"
    }
    return parts.joinToString(" ")
}

@Composable
private fun EntryEditor(
    day: Long,
    entry: JournalEntryEntity?,
    onSave: (JournalEntryEntity) -> Unit,
    importPhotos: suspend (List<android.net.Uri>) -> List<String>
) {
    var did by remember { mutableStateOf(entry?.didToday.orEmpty()) }
    var learned by remember { mutableStateOf(entry?.learned.orEmpty()) }
    var wentWell by remember { mutableStateOf(entry?.wentWell.orEmpty()) }
    var wentWrong by remember { mutableStateOf(entry?.wentWrong.orEmpty()) }
    var improve by remember { mutableStateOf(entry?.improveTomorrow.orEmpty()) }
    var mood by remember { mutableStateOf(entry?.mood ?: 3) }
    val photos = remember {
        mutableStateListOf<String>().also { list ->
            entry?.photoUris?.split("\n")?.filter { it.isNotBlank() }?.let { list.addAll(it) }
        }
    }
    val scope = rememberCoroutineScope()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch { photos.addAll(importPhotos(uris)) }
        }
    }

    XPCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            "How was my day?",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MoodEmojis.forEachIndexed { index, emoji ->
                val value = index + 1
                val selected = mood == value
                val moodScale by animateFloatAsState(
                    targetValue = if (selected) 1.3f else 1f,
                    animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
                    label = "moodScale"
                )
                val moodBg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.surfaceVariant
                    else androidx.compose.ui.graphics.Color.Transparent,
                    animationSpec = tween(250),
                    label = "moodBg"
                )
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(moodBg)
                        .clickable { mood = value }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        emoji,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.graphicsLayer {
                            scaleX = moodScale
                            scaleY = moodScale
                        }
                    )
                    Text(
                        MoodLabels[index],
                        style = MaterialTheme.typography.labelMedium,
                        color = if (mood == value) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        QuestionField("What did I do today?", did) { did = it }
        QuestionField("What new thing did I learn?", learned) { learned = it }
        QuestionField("What went well?", wentWell) { wentWell = it }
        QuestionField("What went wrong?", wentWrong) { wentWrong = it }
        QuestionField("What should I improve tomorrow?", improve) { improve = it }

        Spacer(Modifier.height(8.dp))
        Text(
            "Photos",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            photos.toList().forEach { path ->
                PhotoThumb(path = path, onRemove = { photos.remove(path) })
            }
            OutlinedButton(
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.size(88.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Add photos")
            }
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                val now = System.currentTimeMillis()
                onSave(
                    JournalEntryEntity(
                        id = entry?.id ?: 0,
                        epochDay = day,
                        didToday = did.trim(),
                        learned = learned.trim(),
                        wentWell = wentWell.trim(),
                        wentWrong = wentWrong.trim(),
                        improveTomorrow = improve.trim(),
                        mood = mood,
                        photoUris = photos.joinToString("\n"),
                        createdAtMillis = entry?.createdAtMillis ?: now,
                        updatedAtMillis = now
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (entry == null) "Save entry" else "Update entry")
        }
        entry?.let {
            Spacer(Modifier.height(6.dp))
            Text(
                "Last saved at ${formatTimeOfDay(millisToMinutesOfDay(it.updatedAtMillis))}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun QuestionField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        minLines = 2,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    )
}

@Composable
private fun PhotoThumb(path: String, onRemove: () -> Unit) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) { decodeSampled(path, 400) }
    }
    Box(
        modifier = Modifier
            .size(88.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = "Journal photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Remove photo",
                tint = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

private fun decodeSampled(path: String, maxSide: Int): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
}

@Composable
private fun PastEntryRow(entry: JournalEntryEntity, onClick: () -> Unit) {
    XPCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(MoodEmojis[(entry.mood - 1).coerceIn(0, 4)], style = MaterialTheme.typography.headlineMedium)
            Column(Modifier.padding(start = 12.dp)) {
                Text(
                    dayLabel(entry.epochDay),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val snippet = entry.didToday.ifBlank { entry.wentWell }.ifBlank { "No notes" }
                Text(
                    snippet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
