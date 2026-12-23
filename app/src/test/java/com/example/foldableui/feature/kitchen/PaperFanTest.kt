package com.example.foldableui.feature.kitchen

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.ui.theme.OrimeTheme
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class PaperFanTest {

    @Test
    fun `one more minute in the middle of the swing leaves the fan straight`() = runComposeUiTest {
        var isTimeUp by mutableStateOf(false)
        setContent { OrimeTheme { PaperFan(share = 0.5f, isTimeUp, Modifier.size(200.dp).testTag("fan")) } }
        fun picture() = onNodeWithTag("fan").captureToImage().toPixelMap().buffer
        val straight = picture()

        mainClock.autoAdvance = false
        isTimeUp = true
        waitForIdle()
        mainClock.advanceTimeBy(80)
        isTimeUp = false
        waitForIdle()
        mainClock.advanceTimeBy(2_000)

        assertArrayEquals(straight, picture())
    }
}
