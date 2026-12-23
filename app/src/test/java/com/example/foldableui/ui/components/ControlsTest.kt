package com.example.foldableui.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.R
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.OrimeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class ControlsTest {

    @Test
    fun `a button and its neighbour never move from tap to done`() = runComposeUiTest {
        var phase by mutableStateOf(ActionPhase.Idle)
        setContent {
            OrimeTheme {
                Column(Modifier.wrapContentWidth()) {
                    PaperButton("Send reply", onClick = {}, modifier = Modifier.testTag("button"), phase = phase)
                    Box(Modifier.testTag("neighbour").width(10.dp))
                }
            }
        }
        fun layout() = listOf("button", "neighbour").map { onNodeWithTag(it).getUnclippedBoundsInRoot() }
        val idle = layout()

        val seen = listOf(ActionPhase.Working, ActionPhase.Done, ActionPhase.Idle).flatMap { next ->
            phase = next
            mainClock.autoAdvance = false
            List(6) { mainClock.advanceTimeBy(60); layout() }
        }

        assertTrue(seen.all { it == idle })
    }

    @Test
    fun `a working button ignores further taps`() = runComposeUiTest {
        var taps = 0
        var phase by mutableStateOf(ActionPhase.Idle)
        setContent {
            OrimeTheme { PaperButton("Send", onClick = { taps++; phase = ActionPhase.Working }, phase = phase) }
        }

        repeat(3) { onNodeWithText("Send").performClick() }

        assertEquals(1, taps)
        onNodeWithText("Send").assertIsNotEnabled().assert(hasStateDescription("Working"))
    }

    @Test
    fun `a switch flips and says which way it is`() = runComposeUiTest {
        var on by mutableStateOf(false)
        setContent { OrimeTheme { FlapSwitch(on, { on = it }, label = "Lanterns") } }
        val switch = onNodeWithContentDescription("Lanterns").assertIsOff()

        switch.performClick()

        switch.assertIsOn()
        assertTrue(on)
    }

    @Test
    fun `a slider follows the finger and answers accessibility services`() = runComposeUiTest {
        var value by mutableFloatStateOf(0.2f)
        setContent {
            OrimeTheme { PleatSlider(value, { value = it }, label = "Brightness", modifier = Modifier.width(300.dp)) }
        }
        val slider = onNodeWithContentDescription("Brightness")

        slider.performTouchInput { swipeRight(startX = width * 0.2f, endX = width.toFloat()) }
        assertEquals(1f, value, 0.02f)

        slider.performSemanticsAction(SemanticsActions.SetProgress) { it(0.5f) }
        assertEquals(0.5f, value, 0.001f)
    }

    @Test
    fun `a running clock always stays exactly as wide`() = runComposeUiTest {
        var time by mutableStateOf("11:11")
        setContent { OrimeTheme { RollingText(time, Orime.type.title, Modifier.testTag("time"), isClock = true) } }
        fun width() = onNodeWithTag("time").getUnclippedBoundsInRoot().let { it.right - it.left }
        val before = width()

        time = "08:40"
        mainClock.autoAdvance = false
        val during = List(5) { mainClock.advanceTimeBy(50); width() }

        assertTrue(during.all { it == before })
        onNodeWithText("08:40").assertExists()
    }

    @Test
    fun `tabs show which one is open`() = runComposeUiTest {
        var tab by mutableIntStateOf(0)
        setContent { OrimeTheme { FoldTabs(listOf("Ingredients", "Steps"), tab, { tab = it }) } }

        onNodeWithText("Steps").performClick()

        onNodeWithText("Steps").assertIsSelected()
        assertEquals(1, tab)
    }

    @Test
    fun `a stepper stops at both ends`() = runComposeUiTest {
        var servings by mutableIntStateOf(2)
        setContent { OrimeTheme { PaperStepper(servings, { servings = it }, range = 1..3, label = "Servings") } }

        repeat(4) { onNodeWithContentDescription("Increase servings").performClick() }
        assertEquals(3, servings)
        onNodeWithContentDescription("Increase servings").assertIsNotEnabled()

        repeat(4) { onNodeWithContentDescription("Decrease servings").performClick() }
        assertEquals(1, servings)
    }

    @Test
    fun `every small control is large enough to touch`() = runComposeUiTest {
        setContent {
            OrimeTheme {
                Column {
                    PaperIconButton(R.drawable.ic_close, "Close", onClick = {})
                    PaperIconToggle(false, {}, R.drawable.ic_favorite, R.drawable.ic_favorite_fill, "Like")
                    FlapSwitch(true, {}, label = "Heating")
                    PaperChip("Unread", selected = false, onClick = {})
                }
            }
        }

        listOf("Close", "Like", "Heating").forEach { assertTouchable(it) }
        onNodeWithText("Unread").assertHasClickAction().assertHeightIsAtLeast(48.dp)
    }

    private fun ComposeUiTest.assertTouchable(label: String) {
        onNodeWithContentDescription(label).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }
}
