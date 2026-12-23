package com.example.foldableui.feature.kitchen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.app.Destination
import com.example.foldableui.app.OrimeApp
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.runOrime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class KitchenScreenTest {

    @Test
    fun `more servings change the amounts and move nothing`() = runOrime(TestWindow.Unfolded, Destination.Kitchen) {
        val before = ingredient("White miso").getUnclippedBoundsInRoot()
        onNodeWithContentDescription("White miso, 3 tbsp").assertExists()

        onNodeWithContentDescription("Increase servings").performClick()

        onNodeWithContentDescription("White miso, 4½ tbsp").assertExists()
        assertEquals(before, ingredient("White miso").getUnclippedBoundsInRoot())
    }

    @Test
    fun `no step moves the controls, not even the last one`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Kitchen) {
        val start = onNodeWithText("Start timer").getUnclippedBoundsInRoot()
        val next = onNodeWithText("Next step").getUnclippedBoundsInRoot()

        repeat(nasuDengaku.steps.lastIndex) {
            onNodeWithText("Next step").performClick()
            assertEquals(start, onNodeWithText("Start timer").getUnclippedBoundsInRoot())
        }
        onNodeWithText("Serve").performClick()

        onNodeWithText("Itadakimasu").assertExists()
        assertEquals(next, onNodeWithText("Cook it again").getUnclippedBoundsInRoot())
    }

    @Test
    fun `the timer keeps running on other screens`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Today, Destination.Kitchen) {
        onNodeWithText("08:00").assertExists()
        onNodeWithText("Start timer").performClick()
        onNodeWithText("Pause timer").assertExists()

        onNodeWithText("Today").performClick()
        mainClock.advanceTimeBy(65_000)

        onNodeWithText("halve and score, ready in 34 minutes", substring = true).assertExists()
    }

    @Test
    fun `it says so when the time is up`() = runOrime(TestWindow.Unfolded, Destination.Kitchen) {
        step("Rest").performSemanticsAction(SemanticsActions.OnClick)
        onNodeWithText("03:00").assertExists()
        onNodeWithText("Start timer").performClick()

        mainClock.advanceTimeBy(182_000)

        onNodeWithText("Time is up").assertExists()
    }

    @Test
    fun `on a tabletop the step and its time stand up while the controls lie down`() = runOrime(TestWindow.Tabletop, Destination.Kitchen) {
        assertTrue(onNodeWithText("08:00").getUnclippedBoundsInRoot().bottom <= 425.dp)
        assertTrue(onNodeWithText("Halve and score").getUnclippedBoundsInRoot().bottom <= 425.dp)
        listOf("Start timer", "Next step").forEach { assertTrue(onNodeWithText(it).getUnclippedBoundsInRoot().top >= 425.dp) }
    }

    @Test
    fun `on a flip phone every button of a step lies clear of the dock`() = runOrime(TestWindow.FlipTabletop, Destination.Kitchen) {
        val dock = onNode(hasText("Pack") and hasClickAction()).getUnclippedBoundsInRoot().top

        listOf("Start timer", "Next step", "Back").forEach { button ->
            val bottom = onNodeWithText(button).getUnclippedBoundsInRoot().bottom
            assertTrue("$button ends at $bottom, the dock starts at $dock", bottom <= dock - 10.dp)
        }
    }

    @Test
    fun `the step, the servings and what is gathered survive folding`() = runComposeUiTest {
        var window by mutableStateOf(TestWindow.Unfolded)
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(window.size)) {
                OrimeApp(start = listOf(Destination.Kitchen), hinge = window.hinge)
            }
        }
        ingredient("White miso").performSemanticsAction(SemanticsActions.OnClick)
        onNodeWithContentDescription("Increase servings").performSemanticsAction(SemanticsActions.OnClick)
        step("Grill").performSemanticsAction(SemanticsActions.OnClick)

        listOf(TestWindow.GalaxyS26Ultra, TestWindow.Tabletop, TestWindow.Unfolded).forEach {
            window = it
            waitForIdle()
            step("Grill").assertIsSelected()
        }
        ingredient("White miso, 4½ tbsp").assertIsOn()
    }

    private fun ComposeUiTest.ingredient(name: String) = onNodeWithContentDescription(name, substring = true)

    private fun ComposeUiTest.step(name: String) = onNodeWithContentDescription(", $name", substring = true)
}
