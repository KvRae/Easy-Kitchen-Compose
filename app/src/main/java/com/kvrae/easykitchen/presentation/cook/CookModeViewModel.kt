package com.kvrae.easykitchen.presentation.cook

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.domain.util.DetectedTimer
import com.kvrae.easykitchen.domain.util.RecipeStepParser
import com.kvrae.easykitchen.domain.util.StepTimerDetector
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class CookStep(val text: String, val timers: List<DetectedTimer>)

data class CookTimer(
    val id: Int,
    val label: String,
    val totalMillis: Long,
    val remainingMillis: Long,
    val isRunning: Boolean,
    /** Elapsed-realtime when a running timer hits zero; null when paused or finished. */
    val endsAt: Long?,
) {
    val isFinished: Boolean get() = remainingMillis <= 0L
}

class CookModeViewModel(
    /** Monotonic clock (not wall time), so timers survive clock changes. */
    private val now: () -> Long = SystemClock::elapsedRealtime,
    private val tickMillis: Long = 250L,
) : ViewModel() {

    private val _steps = MutableStateFlow<List<CookStep>>(emptyList())
    val steps: StateFlow<List<CookStep>> = _steps.asStateFlow()

    private val _checkedIngredients = MutableStateFlow<Set<Int>>(emptySet())
    val checkedIngredients: StateFlow<Set<Int>> = _checkedIngredients.asStateFlow()

    private val _timers = MutableStateFlow<List<CookTimer>>(emptyList())
    val timers: StateFlow<List<CookTimer>> = _timers.asStateFlow()

    private val _finished = Channel<CookTimer>(Channel.BUFFERED)
    /** Emits once per timer reaching zero, so the screen can ring/vibrate. */
    val finished: Flow<CookTimer> = _finished.receiveAsFlow()

    private var loadedId: String? = null
    private var nextTimerId = 1
    private var ticker: Job? = null

    fun load(meal: MealDetail) {
        if (loadedId == meal.id && _steps.value.isNotEmpty()) return
        loadedId = meal.id
        _steps.value = RecipeStepParser.parse(meal.instructions).map { CookStep(it, StepTimerDetector.detect(it)) }
        _checkedIngredients.value = emptySet()
    }

    fun toggleIngredient(index: Int) {
        val current = _checkedIngredients.value
        _checkedIngredients.value = if (index in current) current - index else current + index
    }

    fun startTimer(label: String, seconds: Int) {
        val total = seconds * 1000L
        _timers.value = _timers.value + CookTimer(
            id = nextTimerId++,
            label = label,
            totalMillis = total,
            remainingMillis = total,
            isRunning = true,
            endsAt = now() + total,
        )
        ensureTicking()
    }

    fun pause(id: Int) = update(id) { t ->
        if (!t.isRunning) t else t.copy(isRunning = false, remainingMillis = remaining(t), endsAt = null)
    }

    fun resume(id: Int) {
        update(id) { t ->
            if (t.isRunning || t.isFinished) t else t.copy(isRunning = true, endsAt = now() + t.remainingMillis)
        }
        ensureTicking()
    }

    /** Adds a minute; also revives a finished timer ("just one more minute"). */
    fun addMinute(id: Int) {
        update(id) { t ->
            val remaining = remaining(t).coerceAtLeast(0) + 60_000L
            t.copy(
                remainingMillis = remaining,
                totalMillis = t.totalMillis + 60_000L,
                isRunning = true,
                endsAt = now() + remaining,
            )
        }
        ensureTicking()
    }

    fun cancel(id: Int) {
        _timers.value = _timers.value.filterNot { it.id == id }
    }

    private fun remaining(t: CookTimer): Long = t.endsAt?.let { it - now() } ?: t.remainingMillis

    private inline fun update(id: Int, transform: (CookTimer) -> CookTimer) {
        _timers.value = _timers.value.map { if (it.id == id) transform(it) else it }
    }

    private fun ensureTicking() {
        if (ticker?.isActive == true) return
        ticker = viewModelScope.launch {
            while (isActive && _timers.value.any { it.isRunning }) {
                tick()
                delay(tickMillis)
            }
        }
    }

    internal fun tick() {
        val justFinished = mutableListOf<CookTimer>()
        _timers.value = _timers.value.map { t ->
            if (!t.isRunning) return@map t
            val remaining = remaining(t)
            if (remaining <= 0L) {
                t.copy(remainingMillis = 0L, isRunning = false, endsAt = null).also { justFinished += it }
            } else {
                t.copy(remainingMillis = remaining)
            }
        }
        justFinished.forEach { _finished.trySend(it) }
    }
}

fun formatClock(millis: Long): String {
    val totalSeconds = ((millis + 999) / 1000).coerceAtLeast(0)
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
