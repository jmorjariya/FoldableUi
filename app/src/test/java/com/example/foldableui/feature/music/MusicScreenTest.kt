package com.example.foldableui.feature.music

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.app.Destination
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.runOrime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class MusicScreenTest {

    @Test
    fun `the clock runs while it plays and stands still when it does not`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Music) {
        onNode(hasStateDescription("1:52 of 4:44")).assertExists()

        play().performClick()
        mainClock.advanceTimeBy(5_600)
        onNode(hasStateDescription("1:57 of 4:44")).assertExists()

        play().performClick()
        mainClock.advanceTimeBy(5_600)
        onNode(hasStateDescription("1:57 of 4:44")).assertExists()
    }

    @Test
    fun `a track in the list plays when it is tapped`() = runOrime(TestWindow.Unfolded, Destination.Music) {
        play().assertIsOff()

        onNode(hasText("Petal") and hasClickAction()).performScrollTo().performClick()

        play().assertIsOn()
        onNode(hasStateDescription("0:00 of 3:36")).assertExists()
    }

    @Test
    fun `what plays here also plays on Today`() = runOrime(TestWindow.Unfolded, Destination.Music) {
        onNodeWithContentDescription("Previous track").performClick()
        onNodeWithContentDescription("Previous track").performClick()
        play().performClick()
        onNode(hasText("Today") and hasClickAction()).performClick()

        onNode(hasText("Open Sink") and hasText("Low Tide Ensemble")).assertExists()
        play().assertIsOn()
    }

    @Test
    fun `on a tabletop the artwork stands up and the controls lie below the crease`() = runOrime(TestWindow.Tabletop, Destination.Music) {
        assertTrue(artwork().getUnclippedBoundsInRoot().bottom <= 425.dp)
        assertTrue(play().getUnclippedBoundsInRoot().top >= 425.dp)
    }

    @Test
    fun `shuffle and repeat show that they are on by more than a colour`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Music) {
        listOf("Shuffle", "Repeat").forEach { label ->
            fun besideTheIcon() = onNodeWithContentDescription(label).captureToImage().toPixelMap().let { it[it.width / 8, it.height / 2] }
            val off = besideTheIcon()

            onNodeWithContentDescription(label).performClick()
            waitForIdle()

            assertNotEquals(label, off, besideTheIcon())
        }
    }

    @Test
    fun `no control moves from one track to another`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Music) {
        fun places() = listOf(play(), artwork(), onNodeWithContentDescription("Next track"), onNodeWithContentDescription("Shuffle"))
            .map { it.getUnclippedBoundsInRoot() }
        val before = places()

        mainClock.autoAdvance = false
        play().performClick()
        onNodeWithContentDescription("Next track").performClick()
        repeat(12) {
            mainClock.advanceTimeBy(90)
            assertEquals(before, places())
        }
    }

    private fun ComposeUiTest.play() = onNode(isToggleable() and hasContentDescription("Play"))

    private fun ComposeUiTest.artwork() = onNodeWithContentDescription("Eight Folds, turn to move through the album")
}
