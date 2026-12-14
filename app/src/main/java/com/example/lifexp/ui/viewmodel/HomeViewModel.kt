package com.example.lifexp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifexp.data.LifeXPRepository
import com.example.lifexp.data.SettingsRepository
import com.example.lifexp.data.local.TaskEntity
import com.example.lifexp.data.model.LevelInfo
import com.example.lifexp.data.model.SubtaskDraft
import com.example.lifexp.data.model.TaskItem
import com.example.lifexp.data.model.TaskStatus
import com.example.lifexp.data.model.XpMath
import com.example.lifexp.ui.util.todayEpochDay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val todayTasks: List<TaskEntity> = emptyList(),
    val done: Int = 0,
    val pending: Int = 0,
    val scorePercent: Int = 0,
    val upcoming: List<TaskEntity> = emptyList(),
    val level: LevelInfo = LevelInfo(1, 0, XpMath.needed(1)),
    val totalXp: Int = 0,
    val userName: String = "",
    val avatar: String = "",
    val hiddenSections: Set<String> = emptySet()
)

class HomeViewModel(
    private val repo: LifeXPRepository,
    settings: SettingsRepository
) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        repo.allTasks,
        repo.stats,
        settings.userName,
        settings.avatar,
        settings.hiddenHomeSections
    ) { tasks, stats, name, avatar, hidden ->
        val today = todayEpochDay()
        val todays = tasks.filter { it.dueEpochDay == today }
        val done = todays.count { it.status == TaskStatus.COMPLETED }
        val totalXp = stats?.totalXp ?: 0
        HomeUiState(
            todayTasks = todays,
            done = done,
            pending = todays.count {
                it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS
            },
            scorePercent = if (todays.isEmpty()) 0 else done * 100 / todays.size,
            upcoming = tasks
                .filter { it.status == TaskStatus.PENDING && it.dueEpochDay > today }
                .take(3),
            level = XpMath.info(totalXp),
            totalXp = totalXp,
            userName = name,
            avatar = avatar,
            hiddenSections = hidden
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** Every task with its subtasks, for the filters, menu and editor on Home. */
    val allItems: StateFlow<List<TaskItem>> = combine(repo.allTasks, repo.allSubtasks) { tasks, subtasks ->
        val subsByTask = subtasks.groupBy { it.taskId }
        tasks.map { TaskItem(it, subsByTask[it.id].orEmpty()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun pause(task: TaskEntity) {
        viewModelScope.launch { repo.pauseTask(task) }
    }

    fun reschedule(task: TaskEntity, epochDay: Long) {
        viewModelScope.launch { repo.reschedule(task, epochDay) }
    }

    fun delete(task: TaskEntity) {
        viewModelScope.launch { repo.deleteTask(task) }
    }

    init {
        viewModelScope.launch { repo.markOverdueMissed() }
    }

    fun start(task: TaskEntity) {
        viewModelScope.launch { repo.startTask(task) }
    }

    fun delay(task: TaskEntity, minutes: Int) {
        viewModelScope.launch { repo.delayTask(task, minutes) }
    }

    fun cancel(task: TaskEntity) {
        viewModelScope.launch { repo.cancelTask(task) }
    }

    fun setStatus(task: TaskEntity, status: TaskStatus, actualMinutes: Int?) {
        viewModelScope.launch { repo.setStatus(task, status, actualMinutes) }
    }

    fun toggle(task: TaskEntity) {
        viewModelScope.launch {
            if (task.status == TaskStatus.COMPLETED) repo.reopenTask(task)
            else repo.completeTask(task, null)
        }
    }

    fun save(task: TaskEntity, subtasks: List<SubtaskDraft>) {
        viewModelScope.launch { repo.saveTask(task, subtasks) }
    }
}
