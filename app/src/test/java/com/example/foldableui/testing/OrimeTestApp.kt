package com.example.foldableui.testing

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.v2.runComposeUiTest
import com.example.foldableui.app.Destination
import com.example.foldableui.app.OrimeApp
import org.robolectric.RuntimeEnvironment

/** Runs the whole app in [window], already showing the last of [start]. */
@OptIn(ExperimentalTestApi::class)
fun runOrime(
    window: TestWindow = TestWindow.GalaxyS26Ultra,
    vararg start: Destination = arrayOf(Destination.Today),
    dark: Boolean = false,
    fontScale: Float = 1f,
    check: suspend ComposeUiTest.() -> Unit,
) {
    setWindow(window, dark)
    runComposeUiTest {
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                OrimeApp(start = start.toList(), hinge = window.hinge)
            }
        }
        check()
    }
}

/** Resizes the simulated device. Only affects activities started afterwards. */
fun setWindow(window: TestWindow, dark: Boolean = false) {
    val width = window.size.width.value.toInt()
    val height = window.size.height.value.toInt()
    RuntimeEnvironment.setQualifiers("w${width}dp-h${height}dp-${if (dark) "night" else "notnight"}-320dpi")
}

fun isScreen(destination: Destination) =
    SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, destination.title)

@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertShowing(destination: Destination) {
    onNode(isScreen(destination)).assertExists("Expected ${destination.title} to be open")
}
