package com.example.foldableui.feature.calendar

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.app.Destination
import com.example.foldableui.app.OrimeApp
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.assertShowing
import com.example.foldableui.testing.runOrime
import com.example.foldableui.testing.setWindow
import com.example.foldableui.ui.components.PendingAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class CalendarScreenTest {

    @Test
    fun `choosing a day shows what is planned for it`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Calendar) {
        day("Thursday 19 November, 5 events").assertIsSelected()

        day("Friday 20 November, 3 events").performClick()

        day("Friday 20 November, 3 events").assertIsSelected()
        onNodeWithText("Philosopher's Path").assertExists()
        onNodeWithText("Paper workshop").assertDoesNotExist()
    }

    @Test
    fun `nothing moves when the month turns`() = runOrime(TestWindow.Unfolded, Destination.Calendar) {
        fun places() = listOf("Next month", "Previous month", "Add an event").map { onNodeWithContentDescription(it).getUnclippedBoundsInRoot() }
        val before = places()

        mainClock.autoAdvance = false
        repeat(3) {
            onNodeWithContentDescription("Next month").performClick()
            repeat(4) {
                mainClock.advanceTimeBy(100)
                assertEquals(before, places())
            }
        }
        mainClock.autoAdvance = true
        waitForIdle()

        onNodeWithText("February").assertExists()
        day("Friday 19 February, nothing planned").assertExists()
    }

    @Test
    fun `no month has a name that moves the arrows, however large the letters`() =
        runOrime(TestWindow.NarrowCover, Destination.Calendar, fontScale = 2f) {
            fun places() = listOf("Next month", "Previous month").map { onNodeWithContentDescription(it).getUnclippedBoundsInRoot() }
            val before = places()

            repeat(12) {
                onNodeWithContentDescription("Next month").performClick()
                waitForIdle()
                assertEquals(before, places())
            }
        }

    @Test
    fun `large letters put the time over the name of an event, not beside it`() =
        runOrime(TestWindow.Unfolded, Destination.Calendar, fontScale = 1.5f) {
            val time = onNodeWithText("7:00 to 9:30").getUnclippedBoundsInRoot()

            val name = onNodeWithText("Fushimi Inari").getUnclippedBoundsInRoot()

            assertEquals(time.left, name.left)
            assertTrue("The name starts at ${name.top}, the time ends at ${time.bottom}", name.top >= time.bottom)
        }

    @Test
    fun `an event added here is on Today as well, until it is taken back`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Calendar) {
        onNodeWithContentDescription("Add an event").performScrollTo().performClick()
        name().performTextInput("Buy stamps")
        add()

        day("Thursday 19 November, 6 events").assertExists()
        onNode(hasText("Today") and hasClickAction()).performClick()
        onNode(hasText("Buy stamps") and hasClickAction()).assertExists()
    }

    @Test
    fun `an event that was just added can be taken back`() = runOrime(TestWindow.Unfolded, Destination.Calendar) {
        onNodeWithContentDescription("Add an event").performClick()
        add()
        day("Thursday 19 November, 6 events").assertExists()

        onNode(hasText("Undo") and hasClickAction()).performClick()

        day("Thursday 19 November, 5 events").assertExists()
    }

    @Test
    fun `the notice about a new event keeps off the crease`() = runOrime(TestWindow.Unfolded, Destination.Calendar) {
        onNodeWithContentDescription("Add an event").performClick()
        add()

        assertTrue(onNodeWithText("Undo").getUnclippedBoundsInRoot().right <= 426.dp)
    }

    @Test
    fun `nothing moves while an event is being added`() = runOrime(TestWindow.Unfolded, Destination.Calendar) {
        onNodeWithContentDescription("Add an event").performClick()
        fun places() = (listOf("Close without adding", "Next month", "Increase start", "Decrease length").map(::onNodeWithContentDescription) +
            onNode(hasText("Add to the day") and hasClickAction())).map { it.getUnclippedBoundsInRoot() }
        val before = places()

        mainClock.autoAdvance = false
        onNode(hasText("Add to the day") and hasClickAction()).performClick()
        repeat(20) {
            mainClock.advanceTimeBy(100)
            assertEquals(before, places())
            onNodeWithContentDescription("Close without adding").assertIsNotEnabled()
        }
    }

    @Test
    fun `an unfinished event survives folding the device`() = runComposeUiTest {
        var window by mutableStateOf(TestWindow.GalaxyS26Ultra)
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(window.size)) {
                OrimeApp(start = listOf(Destination.Calendar), hinge = window.hinge)
            }
        }
        onNodeWithContentDescription("Add an event").performScrollTo().performClick()
        name().performTextInput("Buy stamps")
        kind("Temple").performScrollTo().performClick()

        listOf(TestWindow.Unfolded, TestWindow.Tabletop, TestWindow.GalaxyS26Ultra).forEach {
            window = it
            waitForIdle()
            name().assertTextContains("Buy stamps")
            kind("Temple").assertIsSelected()
        }
    }

    @Test
    fun `back closes the new event before it leaves the calendar`() {
        setWindow(TestWindow.GalaxyS26Ultra)
        runAndroidComposeUiTest<ComponentActivity> {
            setContent { OrimeApp(start = listOf(Destination.Today, Destination.Calendar), hinge = null) }
            fun back() = runOnUiThread { activity!!.onBackPressedDispatcher.onBackPressed() }
            onNodeWithContentDescription("Add an event").performScrollTo().performClick()
            name().assertExists()

            back()
            name().assertDoesNotExist()
            assertShowing(Destination.Calendar)

            back()
            assertShowing(Destination.Today)
        }
    }

    @Test
    fun `on a tabletop the month stands up and the day lies below the crease`() = runOrime(TestWindow.Tabletop, Destination.Calendar) {
        assertTrue(day("Sunday 6 December, nothing planned").getUnclippedBoundsInRoot().bottom <= 425.dp)
        assertTrue(onNodeWithText("Fushimi Inari").getUnclippedBoundsInRoot().top >= 425.dp)
    }

    private fun ComposeUiTest.day(description: String) = onNodeWithContentDescription(description)

    private fun ComposeUiTest.add() {
        onNode(hasText("Add to the day") and hasClickAction()).performScrollTo().performClick()
        mainClock.advanceTimeBy(PendingAction.WORK_MILLIS + PendingAction.DONE_MILLIS)
    }

    private fun ComposeUiTest.name() = onNode(hasSetTextAction())

    private fun ComposeUiTest.kind(label: String) = onNode(hasText(label) and hasClickAction())
}
