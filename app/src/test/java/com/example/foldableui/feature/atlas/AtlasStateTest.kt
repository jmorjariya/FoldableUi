package com.example.foldableui.feature.atlas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AtlasStateTest {

    private val port = Viewport(Size(400f, 600f), clear = Rect(40f, 90f, 340f, 560f), zoom = 30f..300f)
    private val atlas = AtlasState().also { it.port = port }

    @Test
    fun `it opens on the way to the next stop`() {
        assertEquals("Okazaki", atlas.stop.place)
        assertEquals("Leave in 10 minutes", atlas.headline(atlas.chosen))
        assertEquals("30 minutes on foot, 2.5 km", atlas.detail(atlas.chosen))
    }

    @Test
    fun `it says when to leave for later stops, and when the earlier ones were reached`() {
        assertEquals("Set out at 6:22", atlas.headline(0))
        assertEquals("Arrived at 10:15", atlas.headline(2))
        assertEquals("Leave by 17:13", atlas.headline(4))
    }

    @Test
    fun `the camera stays where it was moved to until a stop is chosen`() {
        val following = atlas.camera

        atlas.move(Offset(80f, 0f), zoom = 1f, focus = Offset.Zero)
        val moved = atlas.camera
        assertEquals(following.centre.x - 80f / following.scale, moved.centre.x, 0.001f)

        atlas.choose(atlas.chosen)
        assertEquals(moved.centre.x, atlas.camera.centre.x, 0.001f)
        atlas.arrival = 1f
        assertEquals(following, atlas.camera)
    }

    @Test
    fun `the whole day is seen from further away`() {
        val following = atlas.camera

        atlas.showWholeDay()
        atlas.arrival = 1f

        val whole = atlas.camera
        assertNotEquals(following, whole)
        atlas.route.stops.forEach { stop ->
            val place = whole.project(stop.at, port)
            assertEquals("${stop.place} is in the picture", place.x, place.x.coerceIn(39f, 341f), 0f)
            assertEquals("${stop.place} is in the picture", place.y, place.y.coerceIn(89f, 561f), 0f)
        }
    }

    @Test
    fun `touching the map or choosing a stop ends the tour of the day`() {
        atlas.isTouring = true
        atlas.move(Offset(5f, 5f), zoom = 1f, focus = Offset.Zero)
        assertFalse(atlas.isTouring)

        atlas.isTouring = true
        atlas.choose(1)
        assertFalse(atlas.isTouring)
    }
}
