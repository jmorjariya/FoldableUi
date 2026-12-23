package com.example.foldableui.ui.paper

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.ui.theme.OrimeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FoldedPaperTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `an unfolded sheet covers its corner`() {
        assertNotEquals(Color.White, render(progress = 0f).nearCorner())
    }

    @Test
    fun `a folded crane leaves the corner bare and keeps paper in the middle`() {
        val pixels = render(progress = 1f)

        assertEquals(Color.White, pixels.nearCorner())
        assertNotEquals(Color.White, pixels[pixels.width / 2, pixels.height * 3 / 4])
    }

    private fun render(progress: Float): PixelMap {
        compose.setContent {
            OrimeTheme(dark = false) {
                FoldedPaper(
                    figure = Figures.Crane,
                    modifier = Modifier.testTag("paper").background(Color.White).size(100.dp),
                    progress = { progress },
                )
            }
        }
        return compose.onNodeWithTag("paper").captureToImage().toPixelMap()
    }

    /** Just inside the flat square, which starts 8% in from the edge. */
    private fun PixelMap.nearCorner() = this[width / 10, height * 9 / 10]
}
