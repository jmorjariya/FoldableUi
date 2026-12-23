package com.example.foldableui.app

import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.setWindow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SystemBarsTest {

    @Test
    fun `icons are light on the red of the first screen and dark on pale paper`() {
        open(Destination.Welcome) {
            assertFalse(bars().isAppearanceLightStatusBars)
            assertFalse(bars().isAppearanceLightNavigationBars)
        }
        open(Destination.Today) {
            assertTrue(bars().isAppearanceLightStatusBars)
            assertTrue(bars().isAppearanceLightNavigationBars)
        }
    }

    @Test
    fun `icons stay readable after the app has moved to the other display`() = open(Destination.Welcome) {
        val unfolded = runOnUiThread {
            android.content.res.Configuration(activity!!.resources.configuration).apply { screenWidthDp = 852; screenHeightDp = 883 }
        }

        runOnUiThread { activity!!.window.decorView.dispatchConfigurationChanged(unfolded) }
        waitForIdle()

        assertFalse(bars().isAppearanceLightStatusBars)
        assertFalse(bars().isAppearanceLightNavigationBars)
    }

    private fun open(destination: Destination, check: AndroidComposeUiTest<ComponentActivity>.() -> Unit) {
        setWindow(TestWindow.GalaxyS26Ultra)
        runAndroidComposeUiTest<ComponentActivity> {
            runOnUiThread { activity!!.enableEdgeToEdge() }
            setContent { OrimeApp(start = listOf(destination), hinge = null) }
            check()
        }
    }

    private fun AndroidComposeUiTest<ComponentActivity>.bars() =
        activity!!.window.let { WindowCompat.getInsetsController(it, it.decorView) }
}
