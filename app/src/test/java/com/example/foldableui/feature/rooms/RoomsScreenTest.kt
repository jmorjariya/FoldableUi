package com.example.foldableui.feature.rooms

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.app.Destination
import com.example.foldableui.app.OrimeApp
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.runOrime
import com.example.foldableui.ui.components.PendingAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class RoomsScreenTest {

    @Test
    fun `touching a room in the house brings its controls and moves nothing`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Rooms) {
        val before = lampSwitch().getUnclippedBoundsInRoot()
        room("Tatami room").assertIsSelected()
        lampSwitch().assertIsOn()

        room("Bath").performTouchInput { click() }

        room("Bath").assertIsSelected()
        lampSwitch().assertIsOff()
        assertEquals(before, lampSwitch().getUnclippedBoundsInRoot())
    }

    @Test
    fun `sliding the light up switches the lamp on`() = runOrime(TestWindow.Unfolded, Destination.Rooms) {
        room("Bath").performSemanticsAction(SemanticsActions.OnClick)

        onNodeWithContentDescription("Brightness").performSemanticsAction(SemanticsActions.SetProgress) { it(0.5f) }

        lampSwitch().assertIsOn()
        onNode(hasStateDescription("50 percent")).assertExists()
        onNodeWithText("4 lamps on").assertExists()
    }

    @Test
    fun `the heater can be set by its dial and by its buttons`() = runOrime(TestWindow.Unfolded, Destination.Rooms) {
        onNodeWithContentDescription("Warmer").performSemanticsAction(SemanticsActions.OnClick)
        onNode(hasStateDescription("22 degrees")).assertExists()

        onNodeWithContentDescription("Temperature").performSemanticsAction(SemanticsActions.SetProgress) { it(18f) }
        onNode(hasStateDescription("18 degrees")).assertExists()
    }

    @Test
    fun `everything goes off in one go, and the same button brings it all back`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Rooms) {
        val before = onNodeWithText("Everything off").getUnclippedBoundsInRoot()
        onNodeWithText("Everything off").performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(PendingAction.WORK_MILLIS + PendingAction.DONE_MILLIS)
        onNodeWithText("All lamps off").assertExists()

        assertEquals(before, onNodeWithText("Bring everything back").getUnclippedBoundsInRoot())
        onNodeWithText("Bring everything back").performSemanticsAction(SemanticsActions.OnClick)

        onNodeWithText("3 lamps on").assertExists()
    }

    @Test
    fun `nothing moves while everything is being switched off`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Rooms) {
        val button = onNode(hasText("Everything off") or hasText("Bring everything back"))
        fun places() = listOf(button, lampSwitch(), room("Kitchen"), onNodeWithContentDescription("Warmer"))
            .map { it.getUnclippedBoundsInRoot() }
        val before = places()

        mainClock.autoAdvance = false
        onNodeWithText("Everything off").performSemanticsAction(SemanticsActions.OnClick)
        repeat(10) {
            mainClock.advanceTimeBy(100)
            assertEquals(before, places())
        }
    }

    @Test
    fun `a lamp that was slid down to nothing comes back as bright as before`() = runOrime(TestWindow.Unfolded, Destination.Rooms) {
        val slider = onNodeWithContentDescription("Brightness")
        slider.performTouchInput { swipe(center, center.copy(x = width * 0.4f)) }
        onNode(hasStateDescription("40 percent")).assertExists()

        slider.performTouchInput { swipe(center, center.copy(x = -20f)) }
        lampSwitch().assertIsOff()
        lampSwitch().performClick()

        onNode(hasStateDescription("40 percent")).assertExists()
    }

    @Test
    fun `touching the house stops it from turning on`() = runOrime(TestWindow.Unfolded, Destination.Rooms) {
        val house = onNodeWithContentDescription("The house")
        mainClock.autoAdvance = false
        house.performTouchInput { swipe(centerLeft, centerRight, durationMillis = 80) }
        mainClock.advanceTimeBy(60)

        house.performTouchInput {
            down(center)
            repeat(3) { moveBy(Offset(-20f, 0f), delayMillis = 32) }
        }
        val held = room("Entry").getUnclippedBoundsInRoot()
        mainClock.advanceTimeBy(300)

        assertEquals(held, room("Entry").getUnclippedBoundsInRoot())
    }

    @Test
    fun `dragging turns the house and leaves the chosen room alone`() = runOrime(TestWindow.Unfolded, Destination.Rooms) {
        val before = room("Entry").getUnclippedBoundsInRoot()

        onNodeWithContentDescription("The house").performTouchInput { swipeRight() }

        assertNotEquals(before, room("Entry").getUnclippedBoundsInRoot())
        room("Tatami room").assertIsSelected()
    }

    @Test
    fun `the lights and the chosen room survive folding`() = runComposeUiTest {
        var window by mutableStateOf(TestWindow.Unfolded)
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(window.size)) {
                OrimeApp(start = listOf(Destination.Rooms), hinge = window.hinge)
            }
        }
        room("Kitchen").performSemanticsAction(SemanticsActions.OnClick)
        lampSwitch().performSemanticsAction(SemanticsActions.OnClick)

        listOf(TestWindow.Tabletop, TestWindow.GalaxyS26Ultra, TestWindow.Unfolded).forEach {
            window = it
            waitForIdle()
            room("Kitchen").assertIsSelected()
            onNodeWithText("2 lamps on").assertExists()
        }
    }

    @Test
    fun `on a flip phone every switch of a room lies clear of the dock`() = runOrime(TestWindow.FlipTabletop, Destination.Rooms) {
        val dock = onNode(hasText("Pack") and hasClickAction()).getUnclippedBoundsInRoot().top

        val bottom = onNodeWithText("Everything off").getUnclippedBoundsInRoot().bottom

        assertTrue("The last switch ends at $bottom, the dock starts at $dock", bottom <= dock - 10.dp)
    }

    @Test
    fun `on a tabletop the house stands up and its switches lie down`() = runOrime(TestWindow.Tabletop, Destination.Rooms) {
        assertTrue(room("Entry").getUnclippedBoundsInRoot().bottom <= 425.dp)
        assertTrue(lampSwitch().getUnclippedBoundsInRoot().top >= 425.dp)
    }

    private fun ComposeUiTest.room(name: String) = onNodeWithContentDescription("$name, lamp", substring = true)

    private fun ComposeUiTest.lampSwitch() = onNodeWithContentDescription("Lamp")
}
