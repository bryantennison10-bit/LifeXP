package com.example.lifexp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.lifexp.data.local.TaskEntity
import com.example.lifexp.data.model.Priority
import com.example.lifexp.data.model.Recurrence
import com.example.lifexp.data.model.SubtaskDraft
import com.example.lifexp.data.model.TaskCategory
import com.example.lifexp.data.model.TaskItem
import com.example.lifexp.ui.util.dayLabel
import com.example.lifexp.ui.util.formatTimeOfDay

private val ReminderOptions: List<Pair<Int?, String>> = listOf(
    null to "None",
    0 to "At time",
    5 to "5 min",
    15 to "15 min",
    30 to "30 min",
    60 to "1 hour"
)

/** Makes the first letter a capital ("brush teeth" -> "Brush teeth"). */
private fun String.capFirst(): String =
    replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

/** Bottom sheet for creating ([initial] = null) or editing a task. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
    initial: TaskItem?,
    defaultDay: Long,
    onDismiss: () -> Unit,
    onSave: (TaskEntity, List<SubtaskDraft>) -> Unit,
    onDelete: ((TaskEntity) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val base = initial?.task

    var title by remember { mutableStateOf(base?.title.orEmpty()) }
    var notes by remember { mutableStateOf(base?.notes.orEmpty()) }
    var category by remember { mutableStateOf(base?.category ?: TaskCategory.PERSONAL) }
    var priority by remember { mutableStateOf(base?.priority ?: Priority.MEDIUM) }
    var day by remember { mutableStateOf(base?.dueEpochDay ?: defaultDay) }
    var time by remember { mutableStateOf(base?.dueTimeMinutes) }
    var recurrence by remember { mutableStateOf(base?.recurrence ?: Recurrence.NONE) }
    var planned by remember { mutableStateOf(base?.plannedMinutes?.toString().orEmpty()) }
    var reminder by remember { mutableStateOf(base?.reminderMinutesBefore) }
    var newSubtask by remember { mutableStateOf("") }
    val subtasks = remember {
        mutableStateListOf<SubtaskDraft>().also { list ->
            initial?.subtasks?.forEach { list.add(SubtaskDraft(it.title, it.done)) }
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val submit: () -> Unit = {
        val pending = newSubtask.trim().capFirst()
        val finalSubtasks = subtasks.map { it.copy(title = it.title.capFirst()) } +
            if (pending.isNotEmpty()) listOf(SubtaskDraft(pending)) else emptyList()
        val entity = (base ?: TaskEntity(title = "", dueEpochDay = day)).copy(
            title = title.trim().capFirst(),
            notes = notes.trim().capFirst(),
            category = category,
            priority = priority,
            dueEpochDay = day,
            dueTimeMinutes = time,
            recurrence = recurrence,
            plannedMinutes = planned.toIntOrNull()?.takeIf { it > 0 },
            reminderMinutesBefore = if (time == null) null else reminder
        )
        onSave(entity, finalSubtasks)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (base == null) "New task" else "Edit task",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                // Bold, so the task name stands out while typing and editing.
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            SectionLabel("Priority")
            // Three equal-width chips with the XP on a second line, so all of them always fit on
            // one row (a long single-line label used to squeeze the last chip into a thin column).
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Priority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        modifier = Modifier.weight(1f),
                        label = {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(p.label, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "+${p.xp} XP",
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }
            }

            SectionLabel("Category")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TaskCategory.entries.forEach { c ->
                    FilterChip(
                        selected = category == c,
                        onClick = { category = c },
                        label = { Text(c.label) }
                    )
                }
            }

            SectionLabel("When")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Rounded.Event, contentDescription = null)
                    Spacer(Modifier.padding(start = 6.dp))
                    Text(dayLabel(day))
                }
                OutlinedButton(onClick = { showTimePicker = true }) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null)
                    Spacer(Modifier.padding(start = 6.dp))
                    Text(time?.let { formatTimeOfDay(it) } ?: "Add time")
                }
                if (time != null) {
                    IconButton(onClick = { time = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear time")
                    }
                }
            }

            SectionLabel("Repeat")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Recurrence.entries.forEach { r ->
                    FilterChip(
                        selected = recurrence == r,
                        onClick = { recurrence = r },
                        label = { Text(r.label) }
                    )
                }
            }

            OutlinedTextField(
                value = planned,
                onValueChange = { planned = it.filter(Char::isDigit).take(4) },
                label = { Text("Planned time (minutes)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            if (time != null) {
                SectionLabel("Remind me")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReminderOptions.forEach { (minutes, label) ->
                        FilterChip(
                            selected = reminder == minutes,
                            onClick = { reminder = minutes },
                            label = { Text(label) }
                        )
                    }
                }
            }

            SectionLabel("Subtasks")
            subtasks.forEachIndexed { index, sub ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = sub.done,
                        onCheckedChange = { subtasks[index] = sub.copy(done = it) }
                    )
                    Text(
                        text = sub.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = { subtasks.removeAt(index) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove subtask")
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newSubtask,
                    onValueChange = { newSubtask = it },
                    label = { Text("Add a subtask") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val t = newSubtask.trim().capFirst()
                        if (t.isNotEmpty()) {
                            subtasks.add(SubtaskDraft(t))
                            newSubtask = ""
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add subtask")
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = submit,
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (base == null) "Add task" else "Save changes")
            }
            if (base != null && onDelete != null) {
                TextButton(
                    onClick = { onDelete(base) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.padding(start = 6.dp))
                    Text("Delete task", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showDatePicker) {
        DayPickerDialog(initialDay = day, onPick = { day = it }, onDismiss = { showDatePicker = false })
    }
    if (showTimePicker) {
        TimePickDialog(
            initialMinutes = time,
            onPick = {
                time = it
                // A new task with a time gets an "at time" notification unless the person chose otherwise.
                if (base == null && reminder == null) reminder = 0
            },
            onDismiss = { showTimePicker = false }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp)
    )
}

/** Date picker that works in epoch-days (LocalDate.toEpochDay()). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayPickerDialog(initialDay: Long, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialDay * MILLIS_PER_DAY)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { onPick(Math.floorDiv(it, MILLIS_PER_DAY)) }
                    onDismiss()
                }
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickDialog(initialMinutes: Int?, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val start = initialMinutes ?: (9 * 60)
    val state = rememberTimePickerState(
        initialHour = start / 60,
        initialMinute = start % 60,
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onPick(state.hour * 60 + state.minute)
                    onDismiss()
                }
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        text = { TimePicker(state = state) }
    )
}

private const val MILLIS_PER_DAY = 86_400_000L
