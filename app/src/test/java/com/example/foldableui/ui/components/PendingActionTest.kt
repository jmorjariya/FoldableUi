package com.example.foldableui.ui.components

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PendingActionTest {

    private val action = PendingAction()
    private var finished = 0

    @Test
    fun `it works, shows that it is done, and is ready again`() = runTest {
        start()
        assertEquals(ActionPhase.Working, action.phase)
        assertEquals(0, finished)

        advanceTimeBy(PendingAction.WORK_MILLIS + 1L)
        assertEquals(ActionPhase.Done, action.phase)
        assertEquals(1, finished)

        advanceUntilIdle()
        assertEquals(ActionPhase.Idle, action.phase)
    }

    @Test
    fun `a second tap while it is working does nothing`() = runTest {
        start()
        start()

        advanceUntilIdle()

        assertEquals(1, finished)
    }

    @Test
    fun `leaving the screen halfway still finishes it, once`() = runTest {
        val job = launch { action.perform { finished++ } }
        runCurrent()

        job.cancel()
        advanceUntilIdle()

        assertEquals(1, finished)
        assertEquals(ActionPhase.Idle, action.phase)
    }

    private fun TestScope.start() {
        launch { action.perform { finished++ } }
        runCurrent()
    }
}
