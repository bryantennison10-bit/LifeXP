package com.example.lifexp.ui.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifexp.data.FocusRepository
import com.example.lifexp.data.local.FocusSessionEntity
import com.example.lifexp.notifications.ReminderScheduler
import com.example.lifexp.ui.util.todayEpochDay
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TimerPhase { IDLE, RUNNING, PAUSED }

data class TimerState(
    val selectedMinutes: Int = 25,
    val phase: TimerPhase = TimerPhase.IDLE,
    val totalMs: Long = 25 * 60_000L,
    val remainingMs: Long = 25 * 60_000L,
    /** Set when a session was just saved, so the screen can celebrate. */
    val finishedMinutes: Int? = null
) {
    val elapsedMs: Long get() = totalMs - remainingMs
    val progress: Float get() = if (totalMs == 0L) 0f else elapsedMs.toFloat() / totalMs
}

data class FocusUiState(
    val timer: TimerState = TimerState(),
    val todayMinutes: Int = 0,
    val todaySessions: Int = 0,
    val recent: List<FocusSessionEntity> = emptyList()
)

class FocusViewModel(
    private val repo: FocusRepository,
    private val scheduler: ReminderScheduler
) : ViewModel() {

    private val timer = MutableStateFlow(TimerState())
    private var tickJob: Job? = null
    private var endAt = 0L

    val state: StateFlow<FocusUiState> = combine(timer, repo.sessions) { t, sessions ->
        val today = todayEpochDay()
        val todays = sessions.filter { it.epochDay == today }
        FocusUiState(
            timer = t,
            todayMinutes = todays.sumOf { it.durationMinutes },
            todaySessions = todays.size,
            recent = sessions.take(5)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusUiState())

    /** Only possible while idle. */
    fun selectMinutes(minutes: Int) {
        if (timer.value.phase != TimerPhase.IDLE) return
        val ms = minutes * 60_000L
        timer.value = TimerState(selectedMinutes = minutes, totalMs = ms, remainingMs = ms)
    }

    fun start() {
        if (timer.value.phase == TimerPhase.RUNNING) return
        endAt = SystemClock.elapsedRealtime() + timer.value.remainingMs
        scheduler.scheduleFocusEnd(
            System.currentTimeMillis() + timer.value.remainingMs,
            timer.value.selectedMinutes
        )
        timer.update { it.copy(phase = TimerPhase.RUNNING, finishedMinutes = null) }
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (true) {
                val left = endAt - SystemClock.elapsedRealtime()
                if (left <= 0) {
                    complete()
                    break
                }
                timer.update { it.copy(remainingMs = left) }
                delay(200)
            }
        }
    }

    fun pause() {
        if (timer.value.phase != TimerPhase.RUNNING) return
        tickJob?.cancel()
        scheduler.cancelFocusEnd()
        val left = (endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0)
        timer.update { it.copy(phase = TimerPhase.PAUSED, remainingMs = left) }
    }

    /** Throw the current session away without saving. */
    fun reset() {
        tickJob?.cancel()
        scheduler.cancelFocusEnd()
        resetState()
    }

    /** End now and keep the time focused so far (if it was at least a minute). */
    fun stopAndSave() {
        val t = timer.value
        if (t.phase == TimerPhase.IDLE) return
        tickJob?.cancel()
        scheduler.cancelFocusEnd()
        val left = if (t.phase == TimerPhase.RUNNING) {
            (endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0)
        } else t.remainingMs
        val minutes = ((t.totalMs - left) / 60_000L).toInt()
        if (minutes >= 1) {
            resetState(finished = minutes)
            viewModelScope.launch { repo.add(minutes) }
        } else {
            resetState()
        }
    }

    fun dismissFinished() {
        timer.update { it.copy(finishedMinutes = null) }
    }

    private fun complete() {
        val minutes = timer.value.selectedMinutes
        resetState(finished = minutes)
        viewModelScope.launch { repo.add(minutes) }
    }

    private fun resetState(finished: Int? = null) {
        val minutes = timer.value.selectedMinutes
        val ms = minutes * 60_000L
        timer.value = TimerState(
            selectedMinutes = minutes,
            totalMs = ms,
            remainingMs = ms,
            finishedMinutes = finished
        )
    }
}
