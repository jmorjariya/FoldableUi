package com.example.foldableui.feature.move

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class ClimbTest {

    private val places = (0..200).map { climb.at(it / 200f) }

    @Test
    fun `the walk leads up to the summit and back to the gate`() {
        assertEquals(climb.at(0f).height, climb.at(1f).height, 0f)
        assertEquals(233f, places.maxOf { it.height }, 1f)

        val summit = climb.stops.single { it.name == "Summit" }
        assertEquals(233f, climb.at(summit.share).height, 0.01f)
    }

    @Test
    fun `it took one hour and fifty-two minutes and never went back in time`() {
        assertEquals(LocalTime.of(7, 8), climb.at(0f).time)
        assertEquals(LocalTime.of(9, 0), climb.at(1f).time)
        assertTrue(places.zipWithNext().all { (earlier, later) -> earlier.time <= later.time })
    }

    @Test
    fun `it covers four point two kilometres at an even pace along the chart`() {
        assertEquals(0f, climb.at(0f).kilometres, 0f)
        assertEquals(2.1f, climb.at(0.5f).kilometres, 0.001f)
        assertEquals(4.2f, climb.at(1f).kilometres, 0.001f)
    }

    @Test
    fun `between two readings the height changes evenly`() {
        val (from, to) = climb.readings.take(2)
        val halfway = climb.at((from.kilometres + to.kilometres) / 2 / climb.length)

        assertEquals((from.height + to.height) / 2, halfway.height, 0.01f)
    }

    @Test
    fun `past either end it stays at the gate`() {
        assertEquals(climb.at(0f), climb.at(-0.4f))
        assertEquals(climb.at(1f), climb.at(1.7f))
    }

    @Test
    fun `a place is called after the stop closest to it`() {
        climb.stops.forEach { stop -> assertEquals(stop, climb.stopAt(stop.share)) }
        assertEquals("Gate", climb.stopAt(0.01f).name)
        assertEquals(climb.stops.map { it.share }.sorted(), climb.stops.map { it.share })
    }
}
