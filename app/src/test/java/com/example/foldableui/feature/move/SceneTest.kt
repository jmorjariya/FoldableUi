package com.example.foldableui.feature.move

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.OrimeTheme
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SceneTest {

    @Test
    fun `every distance stays on the page, clear of the next one`() = listOf(1f, 1.5f, 2f).forEach { scale ->
        val scene = scene(Size(width = 320f, height = 200f), scale)

        val labels = scene.kilometres.indices.map { scene.labelStart(it) to scene.labelStart(it) + scene.kilometres[it].size.width }

        assertTrue("At $scale the labels lie at $labels", labels.first().first >= 0f && labels.last().second <= 320f)
        labels.zipWithNext().forEach { (one, next) -> assertTrue("At $scale $one runs into $next", one.second < next.first) }
    }

    private fun scene(size: Size, fontScale: Float): Scene {
        lateinit var scene: Scene
        val density = Density(1f, fontScale)
        runComposeUiTest {
            setContent {
                OrimeTheme {
                    val measurer = rememberTextMeasurer()
                    val style = Orime.type.small
                    scene = Scene(size, density) { measurer.measure(it, style, density = density) }
                }
            }
            waitForIdle()
        }
        return scene
    }
}
