package com.example.lifexp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifexp.data.LifeXPRepository
import com.example.lifexp.data.local.TaskEntity
import com.example.lifexp.data.model.SubtaskDraft
import com.example.lifexp.data.model.TaskItem
import com.example.lifexp.data.model.TaskStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CalendarViewModel(private val repo: LifeXPRepository) : ViewModel() {

    val tasks: StateFlow<List<TaskItem>> = combine(repo.allTasks, repo.allSubtasks) { tasks, subs ->
        val byTask = subs.groupBy { it.taskId }
        tasks.map { TaskItem(it, byTask[it.id].orEmpty()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { repo.markOverdueMissed() }
    }

    fun complete(task: TaskEntity, actualMinutes: Int?) {
        viewModelScope.launch { repo.completeTask(task, actualMinutes) }
    }

    fun reopen(task: TaskEntity) {
        viewModelScope.launch { repo.reopenTask(task) }
    }

    fun setStatus(task: TaskEntity, status: TaskStatus, actualMinutes: Int?) {
        viewModelScope.launch { repo.setStatus(task, status, actualMinutes) }
    }

    fun save(task: TaskEntity, subtasks: List<SubtaskDraft>) {
        viewModelScope.launch { repo.saveTask(task, subtasks) }
    }
}
