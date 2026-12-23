package com.example.foldableui.ui.motion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class EntranceTest {

    private object AnimationsOff : MotionDurationScale {
        override val scaleFactor = 0f
    }

    @Test
    fun `items start folded away and finish fully open`() = entrance {
        assertNotEquals(Color.Red, centre())

        mainClock.advanceTimeBy(ENTRANCE_MILLIS.toLong() + FRAME)
        assertEquals(Color.Red, centre())
    }

    @Test
    fun `with system animations off the last item is visible straight away`() = entrance(AnimationsOff) {
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()

        assertEquals(Color.Red, centre())
    }

    @Test
    fun `a new item on an open page unfolds, but the first one is simply there`() {
        var letter by mutableStateOf("first")
        entrance(enter = { page -> ItemEntrance(letter, page) }) {
            assertEquals(Color.Red, centre())

            letter = "second"
            waitForIdle()
            mainClock.advanceTimeByFrame()
            assertNotEquals(Color.Red, centre())

            mainClock.advanceTimeBy(ENTRANCE_MILLIS.toLong() + FRAME)
            assertEquals(Color.Red, centre())
        }
    }

    private fun entrance(
        context: CoroutineContext = EmptyCoroutineContext,
        enter: @Composable (@Composable () -> Unit) -> Unit = { ScreenEntrance(it) },
        check: ComposeUiTest.() -> Unit,
    ) = runComposeUiTest(ComposeUiTestConfig(effectContext = context)) {
        mainClock.autoAdvance = false
        setContent {
            enter {
                Box(Modifier.testTag("window").background(Color.White).size(40.dp)) {
                    Box(Modifier.unfoldIn(index = 99).size(40.dp).background(Color.Red))
                }
            }
        }
        mainClock.advanceTimeByFrame()
        check()
    }

    private fun ComposeUiTest.centre(): Color {
        val pixels = onNodeWithTag("window").captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 2]
    }

    private companion object {
        const val FRAME = 32L
    }
}
