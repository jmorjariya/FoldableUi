package com.example.foldableui.feature.move

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.app.Destination
import com.example.foldableui.app.OrimeApp
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.runOrime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

private const val COUNTDOWN_MILLIS = 3_000L

/** The clock ticks four times a second, in step with the frames, so what it shows can lag a little. */
private const val LAG_MILLIS = 600L

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class MoveScreenTest {

    private val controls = listOf("Climb", "Next stop", "Previous stop", "Finish the walk", "Goals")

    private fun ComposeUiTest.places() = controls.map { onNodeWithContentDescription(it, substring = true).getUnclippedBoundsInRoot() }

    private fun ComposeUiTest.slideTo(share: Float) =
        onNodeWithContentDescription("Climb").performSemanticsAction(SemanticsActions.SetProgress) { it(share) }

    @Test
    fun `choosing a goal brings its number to the front and moves nothing`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Move) {
        onNodeWithText("steps, 2,208 past your goal").assertIsDisplayed()
        val before = places()

        onNodeWithContentDescription("64 floors").performClick().assertIsSelected()

        onNodeWithText("floors, 16 to go").assertIsDisplayed()
        assertEquals(before, places())
    }

    @Test
    fun `touching a ring chooses its goal as well`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Move) {
        onNodeWithContentDescription("Goals", substring = true).performTouchInput {
            val radius = minOf(width, height) / 2f
            click(Offset(centerX, centerY + radius * 0.7f))
        }

        onNodeWithContentDescription("64 floors").assertIsSelected()
    }

    @Test
    fun `sliding along the climb tells the time and the height there and moves nothing`() = runOrime(TestWindow.Unfolded, Destination.Move) {
        onNode(hasStateDescription("Summit, 8:25, 233 metres up")).assertExists()
        val before = places()

        slideTo(0f)

        onNode(hasStateDescription("Gate, 7:08, 36 metres up")).assertExists()
        onNodeWithContentDescription("Previous stop").assertIsNotEnabled()
        assertEquals(before, places())
    }

    @Test
    fun `the arrows lead from stop to stop`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Move) {
        slideTo(0f)

        onNodeWithContentDescription("Next stop").performClick()

        onNode(hasStateDescription("Thousand gates, 7:15, 46 metres up")).assertExists()
        onNodeWithContentDescription("Previous stop").assertIsEnabled()
    }

    @Test
    fun `no stop has a name that moves the arrows, however large the letters`() =
        runOrime(TestWindow.NarrowCover, Destination.Move, fontScale = 2f) {
            slideTo(0f)
            waitForIdle()
            val before = places()

            repeat(climb.stops.lastIndex) {
                onNodeWithContentDescription("Next stop").performSemanticsAction(SemanticsActions.OnClick)
                waitForIdle()
                assertEquals(before, places())
            }
        }

    @Test
    fun `large letters leave enough room for both pictures`() = listOf(1.5f, 2f).forEach { scale ->
        runOrime(TestWindow.NarrowCover, Destination.Move, fontScale = scale) {
            // The climb has numbers in it, which need more room as they grow.
            mapOf("Climb" to 95.dp * scale, "Goals" to 110.dp).forEach { (picture, least) ->
                val height = onNodeWithContentDescription(picture, substring = true).getUnclippedBoundsInRoot().height
                assertTrue("$picture is only $height high with letters $scale times as large", height >= least)
            }
        }
    }

    @Test
    fun `the mountain takes all the room that large letters leave`() =
        runOrime(TestWindow.Unfolded, Destination.Move, fontScale = 1.5f) {
            val walk = onNodeWithText("Start a walk").getUnclippedBoundsInRoot()

            val left = TestWindow.Unfolded.size.height - walk.bottom

            assertTrue("There are still $left under the last button", left <= 24.dp)
        }

    @Test
    fun `a walk counts down, runs, pauses and ends without moving a control`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Move) {
        onNodeWithContentDescription("Finish the walk").assertIsNotEnabled()
        val before = places()

        onNodeWithText("Start a walk").performClick()
        onNodeWithText("Cancel").assertIsDisplayed()
        assertEquals(before, places())

        mainClock.advanceTimeBy(COUNTDOWN_MILLIS + LAG_MILLIS)
        onNodeWithText("Pause").assertIsDisplayed()
        mainClock.advanceTimeBy(5_000)
        onNodeWithText("Pause").performClick()
        onNodeWithText("Go on").assertIsDisplayed()
        assertEquals(before, places())

        onNodeWithContentDescription("Finish the walk").assertIsEnabled().performClick()
        onNodeWithText("Start a walk").assertIsDisplayed()
        onNodeWithText("added to your day", substring = true).assertIsDisplayed()
        assertEquals(before, places())
    }

    @Test
    fun `on a tabletop the goals stand up and the climb lies below the crease`() = runOrime(TestWindow.Tabletop, Destination.Move) {
        assertTrue(onNodeWithContentDescription("Goals", substring = true).getUnclippedBoundsInRoot().bottom <= 425.dp)
        assertTrue(onNodeWithContentDescription("Climb").getUnclippedBoundsInRoot().top >= 425.dp)
    }

    @Test
    fun `a running walk goes on when the device folds`() = runComposeUiTest {
        var window by mutableStateOf(TestWindow.GalaxyS26Ultra)
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(window.size)) {
                OrimeApp(start = listOf(Destination.Move), hinge = window.hinge)
            }
        }
        onNodeWithText("Start a walk").performClick()
        mainClock.advanceTimeBy(COUNTDOWN_MILLIS + LAG_MILLIS)

        listOf(TestWindow.Unfolded, TestWindow.Tabletop, TestWindow.GalaxyS26Ultra).forEach {
            window = it
            waitForIdle()
            onNodeWithText("Pause").assertExists()
        }
    }
}
