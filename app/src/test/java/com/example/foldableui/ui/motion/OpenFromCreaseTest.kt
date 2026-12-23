package com.example.foldableui.ui.motion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class OpenFromCreaseTest {

    @Test
    fun `a sheet grows out of its crease until it covers the window`() = runComposeUiTest {
        var open by mutableFloatStateOf(0f)
        setContent {
            Box(Modifier.testTag("window").size(200.dp).background(Color.White)) {
                val crease = Crease(position = 0.5f, isVertical = true)
                Box(Modifier.fillMaxSize().openFromCrease(crease, Color.Black) { open }.background(Color.Red))
            }
        }
        fun covered() = onNodeWithTag("window").captureToImage().toPixelMap().shareOfRow { it.red > it.blue + 0.2f }

        assertEquals(0f, covered(), 0.02f)

        open = 0.5f
        waitForIdle()
        assertTrue("half open covers ${covered()}", covered() in 0.3f..0.99f)

        open = 1f
        waitForIdle()
        assertEquals(1f, covered(), 0f)
    }

    /** Share of the pixels across the middle that satisfy [test]. */
    private fun PixelMap.shareOfRow(test: (Color) -> Boolean) =
        (0 until width).count { test(this[it, height / 2]) } / width.toFloat()
}
