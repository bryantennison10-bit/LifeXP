package com.example.lifexp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifexp.data.LifeXPRepository
import com.example.lifexp.data.local.TaskEntity
import com.example.lifexp.data.model.SubtaskDraft
import com.example.lifexp.data.model.TaskItem
import com.example.lifexp.data.model.TaskStatus
import com.example.lifexp.ui.util.todayEpochDay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    IN_PROGRESS("In progress"),
    UPCOMING("Upcoming"),
    DONE("Done"),
    MISSED("Missed")
}

class TasksViewModel(private val repo: LifeXPRepository) : ViewModel() {

    private val filter = MutableStateFlow(TaskFilter.UPCOMING)
    val selectedFilter: StateFlow<TaskFilter> = filter.asStateFlow()

    val items: StateFlow<List<TaskItem>> = combine(
        repo.allTasks, repo.allSubtasks, filter
    ) { tasks, subtasks, f ->
        val today = todayEpochDay()
        val subsByTask = subtasks.groupBy { it.taskId }
        tasks.filter { t ->
            when (f) {
                TaskFilter.ALL -> true
                TaskFilter.TODAY -> t.dueEpochDay == today
                TaskFilter.IN_PROGRESS -> t.status == TaskStatus.IN_PROGRESS
                TaskFilter.UPCOMING -> t.dueEpochDay > today && t.status == TaskStatus.PENDING
                TaskFilter.DONE -> t.status == TaskStatus.COMPLETED
                TaskFilter.MISSED -> t.status == TaskStatus.MISSED
            }
        }.map { TaskItem(it, subsByTask[it.id].orEmpty()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { repo.markOverdueMissed() }
    }

    fun selectFilter(f: TaskFilter) {
        filter.value = f
    }

    fun save(task: TaskEntity, subtasks: List<SubtaskDraft>) {
        viewModelScope.launch { repo.saveTask(task, subtasks) }
    }

    fun complete(task: TaskEntity, actualMinutes: Int?) {
        viewModelScope.launch { repo.completeTask(task, actualMinutes) }
    }

    fun reopen(task: TaskEntity) {
        viewModelScope.launch { repo.reopenTask(task) }
    }

    fun start(task: TaskEntity) {
        viewModelScope.launch { repo.startTask(task) }
    }

    fun setStatus(task: TaskEntity, status: TaskStatus, actualMinutes: Int?) {
        viewModelScope.launch { repo.setStatus(task, status, actualMinutes) }
    }

    fun pause(task: TaskEntity) {
        viewModelScope.launch { repo.pauseTask(task) }
    }

    fun reschedule(task: TaskEntity, epochDay: Long) {
        viewModelScope.launch { repo.reschedule(task, epochDay) }
    }

    fun delete(task: TaskEntity) {
        viewModelScope.launch { repo.deleteTask(task) }
    }
}
