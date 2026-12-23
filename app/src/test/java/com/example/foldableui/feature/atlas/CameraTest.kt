package com.example.foldableui.feature.atlas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val HALF_PIXEL = 0.5f

class CameraTest {

    private val port = Viewport(Size(400f, 600f), clear = Rect(40f, 90f, 340f, 560f), zoom = 30f..300f)
    private val camera = Camera(centre = Offset(1f, -2f), scale = 100f)

    @Test
    fun `a place is found again where it is drawn`() {
        val place = Offset(2.2f, -3f)

        val found = camera.placeAt(camera.project(place, port), port)

        assertNear(place, found, within = 0.001f)
    }

    @Test
    fun `dragging moves the paper along with the finger`() {
        val place = Offset(1.4f, -1.8f)
        val drag = Offset(60f, -25f)

        val moved = camera.panned(drag, port)

        assertNear(camera.project(place, port) + drag, moved.project(place, port))
    }

    @Test
    fun `what is between the fingers stays there while they zoom`() {
        val fingers = Offset(90f, 480f)
        val place = camera.placeAt(fingers, port)

        val closer = camera.zoomed(1.8f, fingers, port)

        assertEquals(180f, closer.scale, 0.01f)
        assertNear(fingers, closer.project(place, port))
    }

    @Test
    fun `zooming stops at both ends`() {
        assertEquals(300f, camera.zoomed(50f, Offset.Zero, port).scale, 0.01f)
        assertEquals(30f, camera.zoomed(0.001f, Offset.Zero, port).scale, 0.01f)
    }

    @Test
    fun `the paper cannot be dragged out of sight`() {
        val lost = camera.panned(Offset(90_000f, 90_000f), port)

        assertTrue(mapSheet.contains(lost.centre) || lost.centre == mapSheet.topLeft)
    }

    @Test
    fun `whatever is framed fits into the clear part of the picture`() {
        listOf(Rect(-1f, -5f, 1.3f, 2.1f), Rect(0.5f, -3.1f, 2.3f, -2.1f)).forEach { area ->
            val framing = framing(area, port)
            val corners = listOf(area.topLeft, area.bottomRight).map { framing.project(it, port) }

            corners.forEach { corner ->
                assertTrue("$corner", corner.x > 40f - HALF_PIXEL && corner.x < 340f + HALF_PIXEL)
                assertTrue("$corner", corner.y > 90f - HALF_PIXEL && corner.y < 560f + HALF_PIXEL)
            }
        }
    }

    @Test
    fun `on the way from one camera to another the zoom changes evenly`() {
        val end = Camera(Offset(2f, 0f), scale = 25f)

        assertEquals(camera, between(camera, end, 0f))
        assertEquals(50f, between(camera, end, 0.5f).scale, 0.01f)
        assertEquals(end.centre, between(camera, end, 1f).centre)
    }

    private fun assertNear(expected: Offset, actual: Offset, within: Float = HALF_PIXEL) =
        assertTrue("Expected $expected but was $actual", (expected - actual).getDistance() <= within)
}
