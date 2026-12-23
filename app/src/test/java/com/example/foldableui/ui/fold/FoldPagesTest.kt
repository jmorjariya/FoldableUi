package com.example.foldableui.ui.fold

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.verticalHinge
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w900dp-h900dp-mdpi")
class FoldPagesTest {

    @Test
    fun `facing pages keep clear of a gap in the middle`() = runComposeUiTest {
        val gap = verticalHinge(400.dp, 700.dp, isHalfOpen = false, gap = 34.dp)
        setContent { Pages(foldEnvironment(TestWindow.Unfolded.size, gap, hasDock = false)) }

        assertEquals(400.dp, onNodeWithTag("first").getUnclippedBoundsInRoot().right)
        assertEquals(434.dp, onNodeWithTag("second").getUnclippedBoundsInRoot().left)
    }

    @Test
    fun `stacked pages meet on the horizontal crease`() = runComposeUiTest {
        setContent { Pages(TestWindow.Tabletop.environment()) }

        assertEquals(425.dp, onNodeWithTag("first").getUnclippedBoundsInRoot().bottom)
        assertEquals(425.dp, onNodeWithTag("second").getUnclippedBoundsInRoot().top)
        assertEquals(883.dp, onNodeWithTag("second").getUnclippedBoundsInRoot().width)
    }

    @Test
    fun `on a phone the first page takes as much of the height as it asks for`() = runComposeUiTest {
        setContent { Pages(TestWindow.GalaxyS26Ultra.environment(), share = 1 / 3f) }

        assertEquals(297.dp, onNodeWithTag("first").getUnclippedBoundsInRoot().bottom)
        assertEquals(297.dp, onNodeWithTag("second").getUnclippedBoundsInRoot().top)
    }

    @Test
    fun `a page keeps its state while the device moves from flat to tabletop`() = runComposeUiTest {
        var environment by mutableStateOf(TestWindow.Unfolded.environment())
        setContent { Pages(environment) }
        onNodeWithText("tapped 0").performClick()

        environment = TestWindow.Tabletop.environment()
        waitForIdle()

        onNodeWithText("tapped 1").assertExists()
        assertEquals(425.dp, onNodeWithTag("first").getUnclippedBoundsInRoot().height)
    }

    private fun TestWindow.environment() = foldEnvironment(size, hinge, hasDock = false)

    @Composable
    private fun Pages(environment: FoldEnvironment, share: Float = 0.5f) {
        CompositionLocalProvider(LocalFold provides environment) {
            Box(Modifier.requiredSize(environment.window)) {
                FoldPages(
                    first = { Box(Modifier.fillMaxSize().testTag("first")) { Counter() } },
                    second = { Box(Modifier.fillMaxSize().testTag("second")) },
                    share = share,
                )
            }
        }
    }

    @Composable
    private fun Counter() {
        var taps by remember { mutableIntStateOf(0) }
        BasicText("tapped $taps", Modifier.clickable { taps++ })
    }
}
