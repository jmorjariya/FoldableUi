package com.example.foldableui.feature.atlas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.app.Destination
import com.example.foldableui.app.OrimeApp
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.assertShowing
import com.example.foldableui.testing.runOrime
import com.example.foldableui.testing.setWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AtlasScreenTest {

    private fun ComposeUiTest.marker(place: String) = onNodeWithContentDescription("$place on the map")

    private fun ComposeUiTest.row(title: String) = onNode(hasText(title) and isSelectable())

    private fun ComposeUiTest.choose(title: String) = row(title).performSemanticsAction(SemanticsActions.OnClick)

    private fun ComposeUiTest.placeOf(place: String): DpRect = marker(place).getUnclippedBoundsInRoot()

    @Test
    fun `show the way leads to the next stop`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Today) {
        onNodeWithText("Show the way").performClick()

        assertShowing(Destination.Atlas)
        onNodeWithText("Leave in 10 minutes").assertIsDisplayed()
        row("Paper workshop").assertIsSelected()
        marker("Okazaki").assertIsDisplayed().assertIsSelected()
    }

    @Test
    fun `a stop can be chosen in the list as well as on the map`() = runOrime(TestWindow.Unfolded, Destination.Atlas) {
        choose("Nishiki Market")
        marker("Nakagyo").assertIsDisplayed().assertIsSelected()
        onNodeWithText("Arrived at 10:15").assertIsDisplayed()

        marker("Okazaki").performSemanticsAction(SemanticsActions.OnClick)
        row("Paper workshop").assertIsSelected()
    }

    @Test
    fun `choosing a stop moves nothing in the list`() = runOrime(TestWindow.Unfolded, Destination.Atlas) {
        val titles = listOf("Fushimi Inari", "Nishiki Market", "Paper workshop", "Kiyomizu by lantern light", "Cook nasu dengaku")
        val before = titles.map { row(it).getUnclippedBoundsInRoot() }

        titles.forEach { title ->
            choose(title)
            waitForIdle()
            assertEquals(before, titles.map { row(it).getUnclippedBoundsInRoot() })
        }
    }

    @Test
    fun `the map follows a finger, and choosing a stop brings it back`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Atlas) {
        val before = placeOf("Okazaki")

        onNodeWithContentDescription("Map of Kyoto").performTouchInput {
            swipe(Offset(centerX, height * 0.8f), Offset(centerX - 160f, height * 0.8f), durationMillis = 600)
        }
        waitForIdle()
        val dragged = placeOf("Okazaki")
        assertTrue("${before.left} should be to the right of ${dragged.left}", before.left - dragged.left > 50.dp)

        choose("Paper workshop")
        waitForIdle()
        assertEquals(before.left.value, placeOf("Okazaki").left.value, 1f)
    }

    /** Leaves the map gliding on by itself. */
    private fun ComposeUiTest.flick() {
        mainClock.autoAdvance = false
        onNodeWithContentDescription("Map of Kyoto").performTouchInput {
            swipe(Offset(centerX, height * 0.8f), Offset(centerX - 200f, height * 0.8f), durationMillis = 80)
        }
        mainClock.advanceTimeBy(60)
    }

    @Test
    fun `a stop chosen while the map still glides brings it back`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Atlas) {
        val before = placeOf("Okazaki")
        flick()

        choose("Paper workshop")
        mainClock.advanceTimeBy(3_000)

        assertEquals(before.left.value, placeOf("Okazaki").left.value, 1f)
    }

    @Test
    fun `a map that still glides does not end the tour`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Atlas) {
        flick()

        onNodeWithContentDescription("Follow the day").performClick()
        mainClock.advanceTimeBy(300)

        onNodeWithContentDescription("Follow the day").assertIsOn()
    }

    @Test
    fun `a gliding map stops under a finger`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Atlas) {
        flick()

        onNodeWithContentDescription("Map of Kyoto").performTouchInput { down(Offset(centerX, height * 0.8f)) }
        mainClock.advanceTimeByFrame()
        val held = placeOf("Okazaki")
        mainClock.advanceTimeBy(300)

        assertEquals(held, placeOf("Okazaki"))
    }

    @Test
    fun `closer spreads the stops apart, further brings them together`() = runOrime(TestWindow.Unfolded, Destination.Atlas) {
        fun spread() = placeOf("Okazaki").left - placeOf("Nakagyo").left
        val before = spread()

        onNodeWithContentDescription("Closer").performClick()
        waitForIdle()
        assertTrue(spread() > before * 1.3f)

        repeat(2) { onNodeWithContentDescription("Further").performClick() }
        waitForIdle()
        assertTrue(spread() < before)
    }

    @Test
    fun `the whole day shows every stop at once`() = runOrime(TestWindow.NarrowCover, Destination.Atlas) {
        onNodeWithContentDescription("The whole day").performClick()

        listOf("Machiya", "Fushimi", "Nakagyo", "Okazaki", "Higashiyama").forEach { marker(it).assertIsDisplayed() }
    }

    @Test
    fun `the tour goes through the day and stops at home`() = runOrime(TestWindow.Unfolded, Destination.Atlas) {
        onNodeWithContentDescription("Follow the day").performClick()
        onNodeWithContentDescription("Follow the day").assertIsOn()

        mainClock.advanceTimeBy(30_000)
        onNodeWithContentDescription("Follow the day").assertIsOff()
        row("Cook nasu dengaku").assertIsSelected()
    }

    @Test
    fun `on a tabletop the map stands above the crease and the timetable lies below`() = runOrime(TestWindow.Tabletop, Destination.Atlas) {
        val crease = TestWindow.Tabletop.hinge!!.bounds.top

        assertTrue(onNodeWithContentDescription("Map of Kyoto").getUnclippedBoundsInRoot().bottom <= crease)
        assertTrue(row("Paper workshop").getUnclippedBoundsInRoot().top >= crease)
    }

    @Test
    fun `folding the device keeps the chosen stop and shows it on the map`() {
        var window by mutableStateOf(TestWindow.Unfolded)
        setWindow(TestWindow.Unfolded)
        runComposeUiTest {
            setContent {
                DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(window.size)) {
                    OrimeApp(start = listOf(Destination.Atlas), hinge = window.hinge)
                }
            }
            choose("Nishiki Market")
            waitForIdle()
            val open = onNodeWithContentDescription("Map of Kyoto").getUnclippedBoundsInRoot()

            window = TestWindow.GalaxyS26Ultra

            row("Nishiki Market").assertIsSelected()
            marker("Nakagyo").assertIsDisplayed().assertIsSelected()
            assertNotEquals(open.width, onNodeWithContentDescription("Map of Kyoto").getUnclippedBoundsInRoot().width)
        }
    }
}
