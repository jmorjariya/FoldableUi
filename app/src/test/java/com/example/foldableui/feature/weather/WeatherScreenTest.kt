package com.example.foldableui.feature.weather

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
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
class WeatherScreenTest {

    @Test
    fun `sliding along the hours changes the sky and moves nothing`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Weather) {
        onNodeWithContentDescription("Clear over Kyoto at 13:20, 15 degrees").assertExists()
        val before = hours().getUnclippedBoundsInRoot()

        hours().performSemanticsAction(SemanticsActions.SetProgress) { it(1f) }

        onNodeWithContentDescription("Clear over Kyoto at 22:00, 8 degrees").assertExists()
        onNode(hasStateDescription("22:00, 8 degrees")).assertExists()
        assertEquals(before, hours().getUnclippedBoundsInRoot())
    }

    @Test
    fun `dragging across the sky moves the sun as well`() = runOrime(TestWindow.Unfolded, Destination.Weather) {
        onNodeWithContentDescription("over Kyoto", substring = true).performTouchInput { swipeRight() }

        onNode(hasStateDescription("22:00, 8 degrees")).assertExists()
    }

    @Test
    fun `another day brings its own weather, which stays when the device folds`() = runComposeUiTest {
        var window by mutableStateOf(TestWindow.GalaxyS26Ultra)
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(window.size)) {
                OrimeApp(start = listOf(Destination.Weather), hinge = window.hinge)
            }
        }
        day("Sunday 22 November").performSemanticsAction(SemanticsActions.OnClick)

        listOf(TestWindow.Unfolded, TestWindow.Tabletop, TestWindow.GalaxyS26Ultra).forEach {
            window = it
            waitForIdle()
            day("Sunday 22 November").assertIsSelected()
            onNodeWithContentDescription("Rain over Kyoto", substring = true).assertExists()
        }
    }

    @Test
    fun `on a tabletop the sky stands up and the hours lie below the crease`() = runOrime(TestWindow.Tabletop, Destination.Weather) {
        assertTrue(onNodeWithContentDescription("over Kyoto", substring = true).getUnclippedBoundsInRoot().bottom <= 425.dp)
        assertTrue(hours().getUnclippedBoundsInRoot().top >= 425.dp)
    }

    private fun ComposeUiTest.hours() = onNodeWithContentDescription("Time of day")

    private fun ComposeUiTest.day(name: String) = onNodeWithContentDescription(name, substring = true)
}
