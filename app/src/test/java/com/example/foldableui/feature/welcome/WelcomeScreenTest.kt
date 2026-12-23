package com.example.foldableui.feature.welcome

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.app.Destination
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.assertShowing
import com.example.foldableui.testing.runOrime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class WelcomeScreenTest {

    @Test
    fun `dragging far enough leaves a finished crane`() = welcome {
        drag(260f)

        onNodeWithContentDescription("Paper crane").assertExists()
        button("Start the day").assertExists()
    }

    @Test
    fun `a short drag lets the paper fall open again`() = welcome {
        drag(60f)

        onNodeWithContentDescription("Flat sheet of paper").assertExists()
        button("Fold it for me").assertExists()
    }

    @Test
    fun `the day can be started without dragging`() = welcome {
        button("Fold it for me").performClick()
        button("Start the day").performClick()

        assertShowing(Destination.Today)
    }

    @Test
    fun `the button keeps its size and place when its job changes`() = welcome {
        val before = button("Fold it for me").getUnclippedBoundsInRoot()

        button("Fold it for me").performClick()

        assertEquals(before, button("Start the day").getUnclippedBoundsInRoot())
    }

    @Test
    fun `on an unfolded device the paper lies across the crease and the button beside it`() =
        welcome(TestWindow.Unfolded) {
            val paper = onNodeWithContentDescription("Flat sheet of paper").getUnclippedBoundsInRoot()
            val button = button("Fold it for me").getUnclippedBoundsInRoot()

            assertEquals(426f, (paper.left + paper.width / 2).value, 1f)
            assertTrue(button.left > 426.dp)
        }

    private fun welcome(window: TestWindow = TestWindow.GalaxyS26Ultra, check: suspend ComposeUiTest.() -> Unit) =
        runOrime(window, Destination.Welcome, check = check)

    private fun ComposeUiTest.button(label: String) = onNode(hasText(label) and hasClickAction())

    private fun ComposeUiTest.drag(distanceInDp: Float) {
        onNodeWithContentDescription("Flat sheet of paper").performTouchInput {
            swipe(center, center + Offset(0f, -distanceInDp * density), durationMillis = 300)
        }
        waitForIdle()
    }
}
