package com.example.foldableui.ui.paper

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class DyedFigureTest {

    @Test
    fun `a figure that loses its turn while it unfolds still opens all the way`() = runComposeUiTest {
        var isActive by mutableStateOf(false)
        var fold = { 0f }
        setContent {
            val refold = rememberRefold(isActive)
            fold = { refold.value }
        }
        waitForIdle()

        mainClock.autoAdvance = false
        isActive = true
        waitForIdle()
        mainClock.advanceTimeBy(100)
        assertTrue("${fold()}", fold() < 0.95f)
        isActive = false
        waitForIdle()
        mainClock.advanceTimeBy(3_000)

        assertEquals(1f, fold(), 0.001f)
    }
}
