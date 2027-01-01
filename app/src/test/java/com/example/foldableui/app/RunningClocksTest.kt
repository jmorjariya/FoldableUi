package com.example.foldableui.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowSystemClock

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class RunningClocksTest {

    @Test
    fun `the kitchen timer goes on while the device sleeps`() = runComposeUiTest {
        val model = OrimeViewModel(SavedStateHandle())
        setContent { RunningClocks(model) }
        model.kitchen.startOrPause()
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        val before = model.kitchen.remaining

        ShadowSystemClock.simulateDeepSleep(Duration.ofMinutes(2))
        mainClock.advanceTimeBy(1_000)

        assertEquals(before - 121f, model.kitchen.remaining, 0.5f)
    }

    @Test
    fun `the kitchen timer goes on while the activity is being recreated`() = runComposeUiTest {
        val model = OrimeViewModel(SavedStateHandle())
        var isThere by mutableStateOf(true)
        setContent { if (isThere) RunningClocks(model) }
        model.kitchen.startOrPause()
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        val before = model.kitchen.remaining

        isThere = false
        waitForIdle()
        mainClock.advanceTimeBy(60_000)
        assertEquals("nobody tells it the time", before, model.kitchen.remaining, 0.5f)
        isThere = true
        waitForIdle()
        mainClock.advanceTimeBy(1_000)

        assertEquals(before - 61f, model.kitchen.remaining, 0.7f)
    }

    @Test
    fun `the time it was paused does not count`() = runComposeUiTest {
        val model = OrimeViewModel(SavedStateHandle())
        setContent { RunningClocks(model) }
        model.kitchen.startOrPause()
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        model.kitchen.startOrPause()
        waitForIdle()
        val before = model.kitchen.remaining

        mainClock.advanceTimeBy(60_000)
        model.kitchen.startOrPause()
        waitForIdle()
        mainClock.advanceTimeBy(1_000)

        assertEquals(before - 1f, model.kitchen.remaining, 0.7f)
    }
}
