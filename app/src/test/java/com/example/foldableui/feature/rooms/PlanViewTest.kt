package com.example.foldableui.feature.rooms

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class PlanViewTest {

    private val picture = Rect(Offset.Zero, Size(400f, 300f))
    private val turns = List(12) { it * PI.toFloat() / 6 }

    @Test
    fun `a tap finds the room under the finger however the house is turned`() {
        turns.forEach { turn ->
            val view = PlanView(turn, picture)
            Room.entries.forEach { assertEquals("turned by $turn", it, view.roomAt(view.project(it.floor.center))) }
        }
    }

    @Test
    fun `a tap beside the house finds nothing`() {
        assertNull(PlanView(0.6f, picture).roomAt(Offset(2f, 2f)))
    }

    @Test
    fun `the whole house stays in the picture while it turns`() {
        val corners = listOf(Offset.Zero, Offset(HOUSE_WIDTH, 0f), Offset(0f, HOUSE_DEPTH), Offset(HOUSE_WIDTH, HOUSE_DEPTH))
        listOf(picture, Rect(0f, 0f, 260f, 600f), Rect(0f, 0f, 800f, 260f)).forEach { frame ->
            turns.forEach { turn ->
                val view = PlanView(turn, frame)
                corners.flatMap { listOf(view.project(it), view.project(it, WALL_HEIGHT)) }.forEach { point ->
                    assertTrue("$point in $frame", point.x in frame.left..frame.right && point.y in frame.top..frame.bottom)
                }
            }
        }
    }
}
