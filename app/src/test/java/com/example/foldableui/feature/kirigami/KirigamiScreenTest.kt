package com.example.foldableui.feature.kirigami

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.app.Destination
import com.example.foldableui.app.OrimeApp
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.runOrime
import com.example.foldableui.testing.setWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class KirigamiScreenTest {

    private val cutsAtFirst = patterns.first().cuts.size

    private fun ComposeUiTest.paper() = onNodeWithContentDescription("Folded paper")

    private fun ComposeUiTest.assertCuts(count: Int) = onNodeWithText("12 layers, $count cuts").assertIsDisplayed()

    @Test
    fun `dragging around a piece cuts it out, and undo puts it back`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Kirigami) {
        onNodeWithContentDescription("Undo").assertIsNotEnabled()

        paper().performTouchInput {
            down(Offset(centerX - 60f, height * 0.36f))
            listOf(Offset(centerX + 60f, height * 0.36f), Offset(centerX + 60f, height * 0.5f), Offset(centerX - 60f, height * 0.5f)).forEach { moveTo(it) }
            up()
        }
        assertCuts(cutsAtFirst + 1)

        onNodeWithContentDescription("Undo").assertIsEnabled().performClick()
        assertCuts(cutsAtFirst)
        onNodeWithContentDescription("Redo").performClick()
        assertCuts(cutsAtFirst + 1)
    }

    @Test
    fun `a straight stroke across the paper cuts it as well`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Kirigami) {
        assertCuts(7)

        paper().performTouchInput { swipe(Offset(0f, height * 0.62f), Offset(width.toFloat(), height * 0.55f), durationMillis = 400) }

        assertCuts(8)
    }

    @Test
    fun `a tap punches a hole in the paper but not in the air`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Kirigami) {
        onNodeWithContentDescription("New sheet").performClick()
        onNodeWithText("12 layers, not cut yet").assertIsDisplayed()

        paper().performTouchInput { click(Offset(4f, 4f)) }
        onNodeWithText("12 layers, not cut yet").assertIsDisplayed()

        paper().performTouchInput { click(Offset(centerX, height * 0.4f)) }
        onNodeWithText("12 layers, 1 cut").assertIsDisplayed()
    }

    @Test
    fun `every press of a screen reader punches another hole`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Kirigami) {
        onNodeWithContentDescription("New sheet").performClick()

        repeat(3) { paper().performSemanticsAction(SemanticsActions.OnClick) }

        onNodeWithText("12 layers, 3 cuts").assertIsDisplayed()
    }

    @Test
    fun `opening and closing the sheet moves none of the controls`() = runOrime(TestWindow.Unfolded, Destination.Kirigami) {
        val controls = listOf("Undo", "Redo", "New sheet", "Another pattern", "Opened", "Folded paper", "Pine paper")
        fun places() = controls.map { onNodeWithContentDescription(it).getUnclippedBoundsInRoot() }
        val before = places()

        listOf(0f, 0.5f, 1f).forEach { open ->
            onNodeWithContentDescription("Opened").performSemanticsAction(SemanticsActions.SetProgress) { it(open) }
            waitForIdle()
            assertEquals(before, places())
        }
    }

    @Test
    fun `another pattern, other folds and another paper leave everything in its place`() = runOrime(TestWindow.Unfolded, Destination.Kirigami) {
        val controls = listOf("Undo", "Another pattern", "Opened", "Folded paper", "Violet paper", "Pine paper")
        fun places() = controls.map { onNodeWithContentDescription(it).getUnclippedBoundsInRoot() }
        val before = places()

        onNodeWithContentDescription("Another pattern").performClick()
        onNodeWithText(patterns[1].name).assertIsDisplayed()
        assertEquals(before, places())

        onNodeWithText("6 layers").performClick()
        onNodeWithText("6 layers").assertIsSelected()
        assertEquals(before, places())

        onNodeWithContentDescription("Pine paper").performClick().assertIsSelected()
        assertEquals(before, places())
    }

    @Test
    fun `taking hold of the slider stops the sheet from folding up by itself`() = runOrime(TestWindow.Unfolded, Destination.Kirigami) {
        onNodeWithContentDescription("Opened sheet").assertIsDisplayed()
        mainClock.autoAdvance = false
        onNodeWithContentDescription("Fold it up").performClick()
        mainClock.advanceTimeBy(300)

        onNodeWithContentDescription("Opened").performSemanticsAction(SemanticsActions.SetProgress) { it(0.9f) }
        mainClock.autoAdvance = true
        waitForIdle()

        onNodeWithContentDescription("Opened").assertRangeInfoEquals(ProgressBarRangeInfo(0.9f, 0f..1f))
    }

    @Test
    fun `the whole window takes the colour of the paper`() = runOrime(TestWindow.Unfolded, Destination.Kirigami) {
        fun behindRailAndPage() = onRoot().captureToImage().toPixelMap().let { it[it.width / 60, 4] to it[it.width / 9, 4] }
        val (railBefore, pageBefore) = behindRailAndPage()
        assertEquals(railBefore, pageBefore)

        onNodeWithContentDescription("Pine paper").performClick()
        waitForIdle()

        val (rail, page) = behindRailAndPage()
        assertEquals(page, rail)
        assertNotEquals(pageBefore, page)
    }

    @Test
    fun `on a tabletop the sheet opens above the crease and is cut below it`() = runOrime(TestWindow.Tabletop, Destination.Kirigami) {
        val crease = TestWindow.Tabletop.hinge!!.bounds.top

        assertTrue(onNodeWithContentDescription("Opened sheet").getUnclippedBoundsInRoot().bottom <= crease)
        assertTrue(paper().getUnclippedBoundsInRoot().top >= crease)
    }

    @Test
    fun `cuts survive folding the device`() {
        var window by mutableStateOf(TestWindow.Unfolded)
        setWindow(TestWindow.Unfolded)
        runComposeUiTest {
            setContent {
                DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(window.size)) {
                    OrimeApp(start = listOf(Destination.Kirigami), hinge = window.hinge)
                }
            }
            paper().performTouchInput { click(Offset(centerX, height * 0.4f)) }
            assertCuts(cutsAtFirst + 1)

            window = TestWindow.GalaxyS26Ultra

            assertCuts(cutsAtFirst + 1)
            onNodeWithText("Your own cut").assertIsDisplayed()
        }
    }

    @Test
    fun `where there is a hole already, nothing is left to punch`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Kirigami) {
        onNodeWithContentDescription("New sheet").performClick()

        repeat(2) {
            paper().performTouchInput { click(Offset(centerX, height * 0.4f)) }
            waitForIdle()
        }

        onNodeWithText("12 layers, 1 cut").assertIsDisplayed()
    }
}
