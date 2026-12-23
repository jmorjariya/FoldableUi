package com.example.foldableui.feature.kirigami

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

private const val NEARLY = 0.0005f

class FanTest {

    private val allLayers = listOf(6, 8, 12)

    @Test
    fun `a point on the paper is found again`() {
        allLayers.map { wedgeOf(it) }.forEach { wedge ->
            listOf(Offset(0f, 1f), Offset(1f, 0.4f), Offset(0.3f, 0.7f), Offset(1.2f, 1.1f)).forEach { point ->
                assertNear(point, wedge.pointAt(wedge.place(point)))
            }
        }
    }

    @Test
    fun `the wedge stands on its tip and is as wide as its share of the circle`() {
        val wedge = wedgeOf(6)

        assertNear(Offset.Zero, wedge.place(Offset(0.5f, 0f)))
        assertNear(Offset(0f, -1f), wedge.place(Offset(0.5f, 1f)))
        assertEquals(PI.toFloat() / 3, wedge.angle, NEARLY)
        assertEquals("sixty degrees make an even-sided triangle", 1f, (wedge.place(Offset(1f, 1f)) - wedge.place(Offset(0f, 1f))).x, NEARLY)
    }

    @Test
    fun `the paper holds together along every fold, however far it is open`() {
        allLayers.forEach { layers ->
            listOf(0f, 0.2f, 0.5f, 0.77f, 1f).forEach { open ->
                val fan = Fan(wedgeOf(layers), layers, open)
                (0 until layers - 1).forEach { layer ->
                    val fold = Offset(if (layer % 2 == 0) 1f else 0f, 0.8f)
                    assertNear(fan.place(layer, fold), fan.place(layer + 1, fold))
                }
            }
        }
    }

    @Test
    fun `folded up, all layers lie on top of one another`() {
        val wedge = wedgeOf(12)
        val fan = Fan(wedge, 12, open = 0f)
        val point = Offset(0.2f, 0.9f)

        (0 until 12).forEach { assertNear(wedge.place(point), fan.place(it, point)) }
    }

    @Test
    fun `wide open it goes all the way round`() {
        allLayers.forEach { layers ->
            val fan = Fan(wedgeOf(layers), layers, open = 1f)
            val outer = Offset(0f, 1f)

            assertNear(fan.place(0, outer), fan.place(layers - 1, outer))
        }
    }

    @Test
    fun `each hole appears once in every layer, mirrored in every second one`() {
        val fan = Fan(wedgeOf(8), 8, open = 1f)
        val places = (0 until 8).map { fan.place(it, Offset(0.3f, 0.6f)) }

        assertEquals("all as far from the middle", 1, places.map { (it.getDistance() * 1000).toInt() }.distinct().size)
        places.forEach { place -> assertTrue("$place has a mirror image", places.any { (it - Offset(-place.x, place.y)).getDistance() < NEARLY }) }
    }

    private fun assertNear(expected: Offset, actual: Offset) =
        assertTrue("Expected $expected but was $actual", (expected - actual).getDistance() < NEARLY)
}
