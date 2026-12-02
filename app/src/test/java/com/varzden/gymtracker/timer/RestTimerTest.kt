package com.varzden.gymtracker.timer

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RestTimerTest {

    @Test
    fun `counts down to finished using the injected clock`() = runTest {
        val timer = RestTimer(backgroundScope, now = { testScheduler.currentTime })

        timer.start(3_000)
        runCurrent()
        assertEquals(3, running(timer).remainingSeconds)
        assertEquals(1f, running(timer).progress)

        advanceTimeBy(1_500)
        runCurrent()
        assertEquals(2, running(timer).remainingSeconds)

        advanceTimeBy(1_600)
        runCurrent()
        assertEquals(RestTimerState.Finished, timer.state.value)
    }

    @Test
    fun `extend adds time to a running countdown`() = runTest {
        val timer = RestTimer(backgroundScope, now = { testScheduler.currentTime })

        timer.start(60_000)
        advanceTimeBy(10_000)
        runCurrent()
        timer.extend(30_000)
        runCurrent()

        val state = running(timer)
        assertEquals(90_000L, state.totalMillis)
        assertEquals(80_000L, state.remainingMillis)
    }

    @Test
    fun `extend after finishing starts a fresh countdown`() = runTest {
        val timer = RestTimer(backgroundScope, now = { testScheduler.currentTime })

        timer.start(1_000)
        advanceTimeBy(1_001)
        runCurrent()
        assertEquals(RestTimerState.Finished, timer.state.value)

        timer.extend(30_000)
        runCurrent()
        assertEquals(30_000L, running(timer).totalMillis)
    }

    @Test
    fun `stop returns to idle and the old ticker stays dead`() = runTest {
        val timer = RestTimer(backgroundScope, now = { testScheduler.currentTime })

        timer.start(5_000)
        advanceTimeBy(1_000)
        timer.stop()
        advanceTimeBy(10_000)
        runCurrent()

        assertEquals(RestTimerState.Idle, timer.state.value)
    }

    @Test
    fun `starting again replaces the running countdown`() = runTest {
        val timer = RestTimer(backgroundScope, now = { testScheduler.currentTime })

        timer.start(5_000)
        advanceTimeBy(4_000)
        timer.start(60_000)
        advanceTimeBy(2_000)
        runCurrent()

        assertEquals(58, running(timer).remainingSeconds)
    }

    private fun running(timer: RestTimer) = timer.state.value as RestTimerState.Running
}
