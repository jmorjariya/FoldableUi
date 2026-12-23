package com.example.foldableui.feature.mail

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTextExactly
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class MailScreenTest {

    @Test
    fun `back from a letter returns to the list, and back again leaves`() {
        setWindow(TestWindow.GalaxyS26Ultra)
        runAndroidComposeUiTest<ComponentActivity> {
            setContent { OrimeApp(start = listOf(Destination.Today, Destination.Mail), hinge = null) }
            fun back() = runOnUiThread { activity!!.onBackPressedDispatcher.onBackPressed() }

            row("Kiyomizu tonight").performClick()
            onNode(hasTextExactly(LEIF_WRITES)).assertExists()
            row("The boiler, again").assertDoesNotExist()

            back()
            row("The boiler, again").assertExists()
            assertShowing(Destination.Mail)

            back()
            assertShowing(Destination.Today)
        }
    }

    @Test
    fun `an unfolded device shows the letter beside the list`() = runOrime(TestWindow.Unfolded, Destination.Mail) {
        row("Kiyomizu tonight").performClick()

        assertTrue(row("Kiyomizu tonight").getUnclippedBoundsInRoot().right <= 426.dp)
        assertTrue(onNode(hasTextExactly(LEIF_WRITES)).getUnclippedBoundsInRoot().left >= 426.dp)
    }

    @Test
    fun `on a tabletop the letter stands up and the list lies below it`() = runOrime(TestWindow.Tabletop, Destination.Mail) {
        row("Kiyomizu tonight").performClick()

        assertTrue(onNode(hasTextExactly(LEIF_WRITES)).getUnclippedBoundsInRoot().bottom <= 425.dp)
        assertTrue(row("Kiyomizu tonight").getUnclippedBoundsInRoot().top >= 425.dp)
    }

    @Test
    fun `a draft survives folding the device`() = runComposeUiTest {
        var window by mutableStateOf(TestWindow.GalaxyS26Ultra)
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(window.size)) {
                OrimeApp(start = listOf(Destination.Mail), hinge = window.hinge)
            }
        }
        row("Kiyomizu tonight").performClick()
        draft().performTextInput("I will bring")

        listOf(TestWindow.Unfolded, TestWindow.Tabletop, TestWindow.GalaxyS26Ultra).forEach {
            window = it
            waitForIdle()
            draft().assertTextContains("I will bring")
        }
    }

    @Test
    fun `sending a reply moves no control and leaves the reply under the letter`() = runOrime(TestWindow.Unfolded, Destination.Mail) {
        row("Kiyomizu tonight").performClick()
        send().assertIsNotEnabled()
        draft().performTextInput("See you at the gate")
        send().assertIsEnabled()
        fun places() = listOf(send(), draft(), onNodeWithContentDescription("Archive"), row("The boiler, again"))
            .map { it.getUnclippedBoundsInRoot() }
        val before = places()

        mainClock.autoAdvance = false
        send().performClick()
        repeat(20) {
            mainClock.advanceTimeBy(150)
            assertEquals(before, places())
        }
        mainClock.autoAdvance = true
        waitForIdle()

        onNodeWithText("See you at the gate").performScrollTo().assertExists()
        send().assertIsNotEnabled()
    }

    @Test
    fun `an archived letter can be brought back`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Mail) {
        row("Kiyomizu tonight").performClick()
        onNodeWithContentDescription("Archive").performClick()
        row("Kiyomizu tonight").assertDoesNotExist()

        onNodeWithText("Undo").performClick()

        row("Kiyomizu tonight").assertExists()
    }

    @Test
    fun `reading a letter here counts on the Today screen too`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Today) {
        onNode(hasText("2 new letters") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        row("Kiyomizu tonight").performClick()
        onNode(hasText("Today") and hasClickAction()).performClick()

        onNode(hasText("1 new letter") and hasClickAction()).assertExists()
    }

    private fun ComposeUiTest.row(subject: String) = onNode(hasText(subject) and hasClickAction())

    private fun ComposeUiTest.draft() = onNode(hasSetTextAction())

    private fun ComposeUiTest.send() = onNode(hasText("Send") and hasClickAction())

    private companion object {
        const val LEIF_WRITES = "They light the maples at half past five."
    }
}
