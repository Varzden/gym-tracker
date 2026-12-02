package com.varzden.gymtracker.timer

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface RestTimerState {
    data object Idle : RestTimerState

    data class Running(
        val endsAtMillis: Long,
        val totalMillis: Long,
        val remainingMillis: Long,
    ) : RestTimerState {
        /** Whole seconds left, rounded up so the display never shows 0 while time remains. */
        val remainingSeconds: Int get() = ((remainingMillis + 999) / 1000).toInt()

        /** 1.0 when the rest just started, 0.0 when it is over. */
        val progress: Float
            get() = if (totalMillis <= 0) 0f else (remainingMillis.toFloat() / totalMillis).coerceIn(0f, 1f)
    }

    /** The countdown reached zero and nobody has acknowledged it yet. */
    data object Finished : RestTimerState
}

/**
 * Countdown between sets. One instance lives for the whole process so the home screen, the
 * foreground service and its notification actions all observe the same [state].
 *
 * The timer is anchored to an end timestamp rather than counting ticks, so it stays correct
 * if the process is paused for a while. [now] is injectable for tests.
 */
class RestTimer(
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val _state = MutableStateFlow<RestTimerState>(RestTimerState.Idle)
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    private var ticker: Job? = null

    fun start(durationMillis: Long) {
        require(durationMillis > 0) { "Rest duration must be positive" }
        _state.value = RestTimerState.Running(
            endsAtMillis = now() + durationMillis,
            totalMillis = durationMillis,
            remainingMillis = durationMillis,
        )
        restartTicker()
    }

    /** Adds time to a running countdown, or starts a fresh one of that length once it has finished. */
    fun extend(byMillis: Long) {
        require(byMillis > 0) { "Extension must be positive" }
        when (val current = _state.value) {
            is RestTimerState.Running -> {
                val endsAt = current.endsAtMillis + byMillis
                _state.value = current.copy(
                    endsAtMillis = endsAt,
                    totalMillis = current.totalMillis + byMillis,
                    remainingMillis = endsAt - now(),
                )
            }
            RestTimerState.Finished -> start(byMillis)
            RestTimerState.Idle -> Unit
        }
    }

    /** Cancels a running countdown or clears the finished state. */
    fun stop() {
        ticker?.cancel()
        ticker = null
        _state.value = RestTimerState.Idle
    }

    private fun restartTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (true) {
                val current = _state.value as? RestTimerState.Running ?: break
                val remaining = current.endsAtMillis - now()
                if (remaining <= 0) {
                    _state.value = RestTimerState.Finished
                    break
                }
                _state.value = current.copy(remainingMillis = remaining)
                // Wake up on the next whole-second boundary so the displayed seconds tick evenly.
                val untilNextSecond = remaining % 1000L
                delay(if (untilNextSecond == 0L) 1000L else untilNextSecond)
            }
        }
    }
}
