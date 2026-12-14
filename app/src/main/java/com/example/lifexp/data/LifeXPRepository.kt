package com.example.lifexp.data

import com.example.lifexp.data.local.DailyBonusEntity
import com.example.lifexp.data.local.LifeXPDatabase
import com.example.lifexp.data.local.SubtaskEntity
import com.example.lifexp.data.local.TaskEntity
import com.example.lifexp.data.model.Recurrence
import com.example.lifexp.data.model.SubtaskDraft
import com.example.lifexp.data.model.TaskStatus
import com.example.lifexp.data.model.XpMath
import com.example.lifexp.notifications.ReminderScheduler
import java.time.LocalDate
import java.time.LocalDateTime

/** Single entry point for data + game rules (XP, daily bonus, recurrence). */
class LifeXPRepository(
    db: LifeXPDatabase,
    private val reminders: ReminderScheduler? = null
) {
    private val taskDao = db.taskDao()
    private val statsDao = db.statsDao()

    val allTasks = taskDao.observeAll()
    val allSubtasks = taskDao.observeAllSubtasks()
    val stats = statsDao.observe()
    val bonusDays = statsDao.observeBonusDays()

    suspend fun markOverdueMissed() {
        taskDao.markOverdueMissed(LocalDate.now().toEpochDay())
    }

    /** Insert or update a task and replace its subtasks. */
    suspend fun saveTask(task: TaskEntity, subtasks: List<SubtaskDraft>): Long {
        val today = LocalDate.now().toEpochDay()
        // A missed task that gets a future date is live again.
        val fixed = if (task.status == TaskStatus.MISSED && task.dueEpochDay >= today) {
            task.copy(status = TaskStatus.PENDING)
        } else task

        val id = if (fixed.id == 0L) {
            taskDao.insert(fixed)
        } else {
            taskDao.update(fixed)
            fixed.id
        }
        reminders?.schedule(fixed.copy(id = id))
        taskDao.deleteSubtasksFor(id)
        val clean = subtasks.filter { it.title.isNotBlank() }
        if (clean.isNotEmpty()) {
            taskDao.insertSubtasks(clean.map { SubtaskEntity(taskId = id, title = it.title.trim(), done = it.done) })
        }
        return id
    }

    suspend fun completeTask(task: TaskEntity, actualMinutes: Int?) {
        if (task.status == TaskStatus.COMPLETED) return
        val xp = task.priority.xp
        taskDao.update(
            task.copy(
                status = TaskStatus.COMPLETED,
                completedAtMillis = System.currentTimeMillis(),
                actualMinutes = actualMinutes ?: task.actualMinutes,
                xpAwarded = xp
            )
        )
        statsDao.addXp(xp)
        reminders?.cancel(task.id)
        spawnNextOccurrence(task)
        awardDailyBonusIfEarned(task.dueEpochDay)
    }

    /** Marks a pending task as being worked on. Completing it later works exactly as before. */
    suspend fun startTask(task: TaskEntity) {
        if (task.status != TaskStatus.PENDING) return
        taskDao.update(task.copy(status = TaskStatus.IN_PROGRESS))
        reminders?.cancel(task.id)
    }

    /** Moves a task to [target] from any state, keeping XP consistent (taken back when un-completing). */
    suspend fun setStatus(task: TaskEntity, target: TaskStatus, actualMinutes: Int? = null) {
        if (task.status == target) return
        when (target) {
            TaskStatus.COMPLETED -> completeTask(task, actualMinutes)
            TaskStatus.PENDING -> when (task.status) {
                TaskStatus.COMPLETED -> reopenTask(task)
                TaskStatus.IN_PROGRESS -> pauseTask(task)
                else -> Unit
            }
            TaskStatus.IN_PROGRESS -> {
                if (task.status == TaskStatus.COMPLETED) {
                    taskDao.update(
                        task.copy(status = TaskStatus.IN_PROGRESS, completedAtMillis = null, xpAwarded = 0)
                    )
                    statsDao.addXp(-task.xpAwarded)
                    reminders?.cancel(task.id)
                } else {
                    startTask(task)
                }
            }
            TaskStatus.MISSED -> Unit
        }
    }

    /** Puts an in-progress task back to pending. */
    suspend fun pauseTask(task: TaskEntity) {
        if (task.status != TaskStatus.IN_PROGRESS) return
        val updated = task.copy(status = TaskStatus.PENDING)
        taskDao.update(updated)
        reminders?.schedule(updated)
    }

    suspend fun reopenTask(task: TaskEntity) {
        if (task.status != TaskStatus.COMPLETED) return
        taskDao.update(
            task.copy(status = TaskStatus.PENDING, completedAtMillis = null, xpAwarded = 0)
        )
        statsDao.addXp(-task.xpAwarded)
        reminders?.schedule(task.copy(status = TaskStatus.PENDING))
    }

    suspend fun reschedule(task: TaskEntity, newEpochDay: Long) {
        val updated = task.copy(dueEpochDay = newEpochDay, status = TaskStatus.PENDING)
        taskDao.update(updated)
        reminders?.schedule(updated)
    }

    /** Pushes a task [minutes] later, counted from its time or from now, whichever is later. */
    suspend fun delayTask(task: TaskEntity, minutes: Int) {
        val now = LocalDateTime.now()
        val due = task.dueTimeMinutes?.let {
            LocalDate.ofEpochDay(task.dueEpochDay).atStartOfDay().plusMinutes(it.toLong())
        }
        val target = (if (due != null && due.isAfter(now)) due else now).plusMinutes(minutes.toLong())
        val before = if (due == null) 0 else task.reminderMinutesBefore
        // If the earlier warning would already be in the past, remind at the new time instead.
        val reminder = before?.let { if (target.minusMinutes(it.toLong()).isAfter(now)) it else 0 }
        val updated = task.copy(
            dueEpochDay = target.toLocalDate().toEpochDay(),
            dueTimeMinutes = target.hour * 60 + target.minute,
            reminderMinutesBefore = reminder,
            status = TaskStatus.PENDING
        )
        taskDao.update(updated)
        reminders?.schedule(updated)
    }

    /** Drops this task. A repeating task only skips this one and still comes back next time. */
    suspend fun cancelTask(task: TaskEntity) {
        spawnNextOccurrence(task)
        deleteTask(task)
    }

    suspend fun deleteTask(task: TaskEntity) {
        if (task.status == TaskStatus.COMPLETED) statsDao.addXp(-task.xpAwarded)
        reminders?.cancel(task.id)
        taskDao.delete(task)
    }

    suspend fun toggleSubtask(subtask: SubtaskEntity) {
        taskDao.updateSubtask(subtask.copy(done = !subtask.done))
    }

    // ---- game rules -------------------------------------------------------

    private suspend fun awardDailyBonusIfEarned(epochDay: Long) {
        val dayTasks = taskDao.getForDay(epochDay)
        if (dayTasks.isEmpty() || !dayTasks.all { it.status == TaskStatus.COMPLETED }) return
        // insertBonus returns -1 when this day already got its bonus.
        if (statsDao.insertBonus(DailyBonusEntity(epochDay)) != -1L) {
            statsDao.addXp(XpMath.DAILY_BONUS_XP)
        }
    }

    private suspend fun spawnNextOccurrence(task: TaskEntity) {
        val date = LocalDate.ofEpochDay(task.dueEpochDay)
        val next = when (task.recurrence) {
            Recurrence.NONE -> return
            Recurrence.DAILY -> date.plusDays(1)
            Recurrence.WEEKLY -> date.plusWeeks(1)
            Recurrence.MONTHLY -> date.plusMonths(1)
        }.toEpochDay()
        if (taskDao.countSame(task.title, next) > 0) return

        val nextTask = task.copy(
            id = 0,
            dueEpochDay = next,
            status = TaskStatus.PENDING,
            actualMinutes = null,
            completedAtMillis = null,
            xpAwarded = 0,
            createdAtMillis = System.currentTimeMillis()
        )
        val newId = taskDao.insert(nextTask)
        reminders?.schedule(nextTask.copy(id = newId))
        val subs = taskDao.getSubtasks(task.id)
        if (subs.isNotEmpty()) {
            taskDao.insertSubtasks(subs.map { it.copy(id = 0, taskId = newId, done = false) })
        }
    }
}
