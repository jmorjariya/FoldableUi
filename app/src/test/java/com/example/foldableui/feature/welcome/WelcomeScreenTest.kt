package com.example.foldableui.feature.welcome

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.app.Destination
import com.example.foldableui.app.OrimeApp
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.assertShowing
import com.example.foldableui.testing.runOrime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.SensorBuilder
import org.robolectric.shadows.SensorEventBuilder

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class WelcomeScreenTest {

    @Test
    fun `dragging far enough leaves a finished crane`() = welcome {
        drag(260f)

        onNodeWithContentDescription("Paper crane").assertExists()
        button("Start the day").assertExists()
    }

    @Test
    fun `a short drag lets the paper fall open again`() = welcome {
        drag(60f)

        onNodeWithContentDescription("Flat sheet of paper").assertExists()
        button("Fold it for me").assertExists()
    }

    @Test
    fun `the day can be started without dragging`() = welcome {
        button("Fold it for me").performClick()
        button("Start the day").performClick()

        assertShowing(Destination.Today)
    }

    @Test
    fun `the button keeps its size and place when its job changes`() = welcome {
        val before = button("Fold it for me").getUnclippedBoundsInRoot()

        button("Fold it for me").performClick()

        assertEquals(before, button("Start the day").getUnclippedBoundsInRoot())
    }

    @Test
    fun `on an unfolded device the paper lies across the crease and the button beside it`() =
        welcome(TestWindow.Unfolded) {
            val paper = onNodeWithContentDescription("Flat sheet of paper").getUnclippedBoundsInRoot()
            val button = button("Fold it for me").getUnclippedBoundsInRoot()

            assertEquals(426f, (paper.left + paper.width / 2).value, 1f)
            assertTrue(button.left > 426.dp)
        }

    @Test
    fun `the largest letters leave the button its place`() = runOrime(TestWindow.NarrowCover, Destination.Welcome, fontScale = 2f) {
        val button = button("Fold it for me").getUnclippedBoundsInRoot()

        assertTrue("$button", button.height >= 48.dp && button.bottom <= 800.dp)
    }

    @Test
    fun `once the device has been flat the words mention its hinge, and nothing moves`() {
        val hinge = addHinge()
        welcome(TestWindow.NarrowCover) {
            hinge(90f)
            waitForIdle()
            val before = listOf(onNodeWithText("Orime"), button("Fold it for me")).map { it.getUnclippedBoundsInRoot() }
            onNodeWithText("Bend your device", substring = true).assertDoesNotExist()

            hinge(180f)
            waitForIdle()
            onNodeWithText("Bend your device", substring = true).assertExists()
            assertEquals(before, listOf(onNodeWithText("Orime"), button("Fold it for me")).map { it.getUnclippedBoundsInRoot() })

            hinge(90f)
            waitForIdle()
            onNodeWithContentDescription("Paper crane").assertExists()
        }
    }

    /** Gives the device a hinge sensor, and returns a way to move it. */
    private fun addHinge(): (Float) -> Unit {
        val sensors = ApplicationProvider.getApplicationContext<Context>().getSystemService(SensorManager::class.java)
        val hinge = SensorBuilder.newBuilder().setType(Sensor.TYPE_HINGE_ANGLE).build()
        shadowOf(sensors).addSensor(hinge)
        return { degrees ->
            val reading = SensorEventBuilder.newBuilder(hinge, floatArrayOf(degrees)).build()
            shadowOf(sensors).sendSensorEventToListeners(reading)
        }
    }

    private fun welcome(window: TestWindow = TestWindow.GalaxyS26Ultra, check: suspend ComposeUiTest.() -> Unit) =
        runOrime(window, Destination.Welcome, check = check)

    private fun ComposeUiTest.button(label: String) = onNode(hasText(label) and hasClickAction())

    private fun ComposeUiTest.drag(distanceInDp: Float) {
        onNodeWithContentDescription("Flat sheet of paper").performTouchInput {
            swipe(center, center + Offset(0f, -distanceInDp * density), durationMillis = 300)
        }
        waitForIdle()
    }

    @Test
    fun `the crane is finished even if the device is opened halfway through`() = runComposeUiTest {
        var window by mutableStateOf(TestWindow.GalaxyS26Ultra)
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(window.size)) {
                OrimeApp(start = listOf(Destination.Welcome), hinge = window.hinge)
            }
        }
        waitForIdle()
        fun paper() = onNodeWithContentDescription("Paper crane").captureToImage().toPixelMap().let { map ->
            (0 until map.width step 8).flatMap { x -> (0 until map.height step 8).map { y -> map[x, y] } }
        }
        mainClock.autoAdvance = false
        button("Fold it for me").performClick()
        mainClock.advanceTimeBy(400)

        window = TestWindow.Unfolded
        mainClock.advanceTimeBy(300)
        val halfway = paper()
        mainClock.advanceTimeBy(1_000)

        val changed = halfway.zip(paper()).count { (before, after) -> before != after }
        assertTrue("$changed of ${halfway.size}", changed > halfway.size / 4)
    }
}
