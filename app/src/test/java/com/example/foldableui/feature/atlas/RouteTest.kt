package com.example.foldableui.feature.atlas

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val ONE_METRE = 0.001f

class RouteTest {

    private val route = todaysRoute

    @Test
    fun `the day leads from the house up to the gate, through the city and home again`() {
        val expected = listOf("Machiya", "Fushimi", "Nakagyo", "Okazaki", "Higashiyama", "Machiya")

        assertEquals(expected, route.stops.map { it.place })
        assertEquals(route.stops.first().at, route.stops.last().at)
    }

    @Test
    fun `every leg starts where the one before it ended`() {
        route.legs.forEachIndexed { index, leg ->
            assertEquals(route.stops[index].at, leg.path.first())
            assertEquals(route.stops[index + 1].at, leg.path.last())
        }
    }

    @Test
    fun `nobody has to leave before they have finished`() {
        route.legs.drop(1).forEachIndexed { index, leg ->
            val before = route.stops[index + 1].event!!
            assertTrue("${before.title} would end too late", leg.leave >= before.end)
        }
    }

    @Test
    fun `distances and directions are those of the real city`() {
        val station = kyoto(34.9858, 135.7588)
        val delta = kyoto(35.0300, 135.7720)

        assertEquals(5.07f, (delta - station).getDistance(), 0.02f)
        assertTrue("North is up", delta.y < station.y)
        assertTrue("East is on the right", delta.x > station.x)
    }

    @Test
    fun `whole numbers are stops, and the way between them is covered at an even speed`() {
        route.stops.forEachIndexed { index, stop ->
            assertEquals(0f, (route.pointAt(index.toFloat()) - stop.at).getDistance(), ONE_METRE)
        }
        val leg = route.legs[2]
        assertEquals(leg.length / 4, lengthOf(route.between(2f, 2.25f)), ONE_METRE)
        assertEquals(leg.length / 2, lengthOf(route.between(2.25f, 2.75f)), ONE_METRE)
    }

    @Test
    fun `a stretch can reach across a stop, and is empty before the start`() {
        val stretch = route.between(1.5f, 2.5f)

        assertTrue(route.stops[2].at in stretch)
        assertEquals((route.legs[1].length + route.legs[2].length) / 2, lengthOf(stretch), ONE_METRE)
        assertEquals(0f, lengthOf(route.between(-1f, 0f)), ONE_METRE)
    }

    private fun lengthOf(path: List<Offset>): Float =
        path.zipWithNext { a, b -> (b - a).getDistance() }.sum()
}
