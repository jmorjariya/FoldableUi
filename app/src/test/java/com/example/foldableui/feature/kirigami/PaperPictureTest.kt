package com.example.foldableui.feature.kirigami

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

private const val RADIUS = 400f

@RunWith(AndroidJUnit4::class)
class PaperPictureTest {

    @Test
    fun `a hole is missing from the picture, and the paper around it is not`() {
        val wedge = wedgeOf(8)
        val picture = PaperPicture(wedge, listOf(punch(Offset(0.5f, 0.5f), wedge)), RADIUS)
        val pixels = picture.image.toPixelMap()
        fun alphaAt(point: Offset): Float {
            val (x, y) = picture.tip + wedge.place(point) * RADIUS
            return pixels[x.toInt(), y.toInt()].alpha
        }

        assertEquals("the hole", 0f, alphaAt(Offset(0.5f, 0.5f)), 0f)
        assertEquals("beside the hole", 1f, alphaAt(Offset(0.5f, 0.7f)), 0f)
        assertEquals("outside the paper", 0f, alphaAt(Offset(0.05f, 1.02f)), 0f)
    }
}
