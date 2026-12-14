package com.example.lifexp.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifexp.data.JournalRepository
import com.example.lifexp.data.LifeXPRepository
import com.example.lifexp.data.local.JournalEntryEntity
import com.example.lifexp.data.local.TaskEntity
import com.example.lifexp.ui.util.todayEpochDay
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class JournalViewModel(
    private val repo: JournalRepository,
    taskRepo: LifeXPRepository,
    private val app: Application
) : ViewModel() {

    private val selectedDay = MutableStateFlow(todayEpochDay())
    val day: StateFlow<Long> = selectedDay.asStateFlow()

    val entry: StateFlow<JournalEntryEntity?> = selectedDay
        .flatMapLatest { repo.observeByDay(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The tasks planned for the selected day, for the planned-vs-actual summary. */
    val dayTasks: StateFlow<List<TaskEntity>> = combine(taskRepo.allTasks, selectedDay) { tasks, d ->
        tasks.filter { it.dueEpochDay == d }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val history: StateFlow<List<JournalEntryEntity>> = repo.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        // Remove photo files that no journal entry uses any more.
        viewModelScope.launch { repo.deleteOrphanPhotos(File(app.filesDir, "journal")) }
    }

    fun selectDay(epochDay: Long) {
        selectedDay.value = epochDay.coerceAtMost(todayEpochDay())
    }

    fun save(entry: JournalEntryEntity) {
        viewModelScope.launch { repo.save(entry) }
    }

    /** Copies picked photos into app storage so they survive the picker's URI permissions. */
    suspend fun importPhotos(uris: List<Uri>): List<String> = withContext(Dispatchers.IO) {
        val dir = File(app.filesDir, "journal").apply { mkdirs() }
        uris.mapNotNull { uri ->
            runCatching {
                val target = File(dir, "${UUID.randomUUID()}.jpg")
                app.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                } ?: return@runCatching null
                target.absolutePath
            }.getOrNull()
        }
    }
}
