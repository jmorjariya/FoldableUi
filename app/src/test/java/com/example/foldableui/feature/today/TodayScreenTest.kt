package com.example.foldableui.feature.today

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.app.Destination
import com.example.foldableui.app.colors
import com.example.foldableui.day.Day
import com.example.foldableui.day.Event
import com.example.foldableui.day.EventKind
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.assertShowing
import com.example.foldableui.testing.runOrime
import com.example.foldableui.ui.theme.OnSheet
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.OrimeTheme
import java.time.LocalTime
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class TodayScreenTest {

    @Test
    fun `the next event leads the page with the time that is left`() = runOrime {
        onNodeWithText("In 40 minutes").assertExists()
        onNode(hasText("Paper workshop") and hasText("In 40 minutes")).assertExists()
    }

    @Test
    fun `what is over stays folded up until it is tapped`() = runOrime(TestWindow.Unfolded) {
        onNodeWithText(INARI_NOTE).assertDoesNotExist()

        panel("Fushimi Inari").performClick()
        onNodeWithText(INARI_NOTE).assertExists()

        panel("Fushimi Inari").performClick()
        onNodeWithText(INARI_NOTE).assertDoesNotExist()
    }

    @Test
    fun `two walks on one day are folded up one by one`() {
        val walks = listOf(9, 16).map { hour ->
            Event(Day.date, LocalTime.of(hour, 0), LocalTime.of(hour, 30), "Walk", "Kamo river", "From $hour o'clock.", EventKind.Walk)
        }
        runComposeUiTest {
            setContent {
                OrimeTheme {
                    OnSheet(Destination.Today.colors(Orime.paper)) {
                        var turnedOver by remember { mutableStateOf(emptyList<String>()) }
                        DayStrip(walks, LocalTime.of(6, 0), turnedOver) { turnedOver = turnedOver + it }
                    }
                }
            }

            onAllNodes(hasText("Walk") and hasClickAction()).onFirst().performClick()

            onNodeWithText("From 9 o'clock.").assertDoesNotExist()
            onNodeWithText("From 16 o'clock.").assertExists()
        }
    }

    @Test
    fun `the plan lies on the left page and the tiles on the right`() = runOrime(TestWindow.Unfolded) {
        assertTrue(panel("Paper workshop").getUnclippedBoundsInRoot().right <= 426.dp)
        assertTrue(tile("15°").getUnclippedBoundsInRoot().left >= 426.dp)
    }

    @Test
    fun `on a tabletop the day lies beside the next event and every tile is in sight`() = runOrime(TestWindow.Tabletop) {
        val hero = onNodeWithText("Show the way").getUnclippedBoundsInRoot()
        assertTrue(panel("Fushimi Inari").getUnclippedBoundsInRoot().left >= hero.right)

        val dock = onNode(hasText("Pack") and hasClickAction()).getUnclippedBoundsInRoot()
        listOf("15°", "Crane", "2 new letters", "¥4,470", "14,208", "3 lamps on", "Nasu dengaku").forEach {
            assertTrue(it, tile(it).getUnclippedBoundsInRoot().bottom <= dock.top)
        }
    }

    @Test
    fun `on a tile large letters keep clear of the figure`() = runOrime(TestWindow.Unfolded, fontScale = 1.5f) {
        val tile = tile("Clear all day").getUnclippedBoundsInRoot()

        val words = onNodeWithText("Clear all day", useUnmergedTree = true).getUnclippedBoundsInRoot()

        assertTrue("The words end at ${words.bottom}, the tile at ${tile.bottom}", words.bottom <= tile.bottom - FigureRoom)
    }

    @Test
    fun `a tile is no higher than what is on it needs`() = runOrime(TestWindow.PhoneLandscape) {
        val tile = tile("Clear all day").getUnclippedBoundsInRoot()

        assertTrue("The weather is ${tile.height} high", tile.height <= 200.dp)
    }

    @Test
    fun `a tile opens the screen it comes from`() = runOrime {
        tile("15°").performScrollTo().performClick()

        assertShowing(Destination.Weather)
    }

    @Test
    fun `the way to the next event is one tap from here`() = runOrime {
        onNodeWithText("Show the way").performClick()

        assertShowing(Destination.Atlas)
    }

    @Test
    fun `the desk can be turned dark and light again`() = runOrime {
        val lamp = onNodeWithContentDescription("Dark paper").assertIsOff()

        lamp.performClick()
        onNodeWithContentDescription("Dark paper").assertIsOn()

        lamp.performClick()
        onNodeWithContentDescription("Dark paper").assertIsOff()
    }

    private fun ComposeUiTest.panel(title: String) = onNode(hasText(title) and hasClickAction() and !hasText("In 40 minutes"))

    private fun ComposeUiTest.tile(text: String) = onNode(hasText(text) and hasClickAction())

    private companion object {
        const val INARI_NOTE = "Up through the gates before the crowds. 233 metres to the summit."

        /** What a figure in the lower corner of a tile takes up, with the margin under it. */
        val FigureRoom = 80.dp
    }
}
