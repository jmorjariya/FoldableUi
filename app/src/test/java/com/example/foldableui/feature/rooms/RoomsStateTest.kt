package com.example.foldableui.feature.rooms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomsStateTest {

    private val rooms = RoomsState()

    private fun lamp(room: Room) = rooms.settings.getValue(room).lamp
    private fun heater(room: Room) = rooms.settings.getValue(room).heater

    @Test
    fun `three lamps are on and the tatami room is kept at 21 degrees`() {
        assertEquals(3, rooms.lampsOn)
        assertEquals("3 lamps on", rooms.lamps)
        assertEquals("and 21° in the tatami room", rooms.warmth)
    }

    @Test
    fun `the rooms fill the plan without overlapping`() {
        val area = Room.entries.sumOf { (it.floor.width * it.floor.height).toDouble() }.toFloat()
        val overlaps = Room.entries.flatMap { a -> Room.entries.filter { b -> a < b && a.floor.overlaps(b.floor) } }

        assertEquals(HOUSE_WIDTH * HOUSE_DEPTH, area, 0.001f)
        assertEquals(emptyList<Room>(), overlaps)
    }

    @Test
    fun `dimming a lamp to nothing switches it off, and it comes back as bright as it was`() {
        rooms.dim(Room.Kitchen, 0.4f)
        rooms.keepBrightness(Room.Kitchen)
        assertTrue(lamp(Room.Kitchen).isOn)

        rooms.dim(Room.Kitchen, 0f)
        assertFalse(lamp(Room.Kitchen).isOn)

        rooms.switchLamp(Room.Kitchen, true)
        assertEquals(0.4f, lamp(Room.Kitchen).brightness)
    }

    @Test
    fun `a heater stays between its coolest and its warmest, and setting it switches it on`() {
        rooms.switchHeater(Room.Tatami, false)

        rooms.heat(Room.Tatami, 40)
        assertEquals(Heater(isOn = true, degrees = 26), heater(Room.Tatami))

        rooms.heat(Room.Tatami, 2)
        assertEquals(16, heater(Room.Tatami)?.degrees)
    }

    @Test
    fun `there is nothing to heat in the garden`() {
        rooms.heat(Room.Garden, 20)
        rooms.switchHeater(Room.Garden, true)

        assertNull(heater(Room.Garden))
    }

    @Test
    fun `everything can be switched off at once and brought back exactly as it was`() {
        rooms.dim(Room.Bath, 0.3f)
        val before = rooms.settings

        rooms.everythingOff()
        assertEquals("All lamps off", rooms.lamps)
        assertEquals("and no heater on", rooms.warmth)
        assertTrue(rooms.settings.values.none { it.heater?.isOn == true })

        rooms.undo()
        assertEquals(before, rooms.settings)
    }

    @Test
    fun `once something is switched on again there is nothing left to bring back`() {
        rooms.everythingOff()
        rooms.switchLamp(Room.Entry, true)

        assertNull(rooms.before)
        rooms.undo()
        assertEquals(1, rooms.lampsOn)
    }

    @Test
    fun `there is something to switch off until the last lamp and heater are off`() {
        assertTrue(rooms.isAnythingOn)

        listOf(Room.Tatami, Room.Kitchen, Room.Entry).forEach { rooms.switchLamp(it, false) }
        assertTrue(rooms.isAnythingOn)

        rooms.switchHeater(Room.Tatami, false)
        assertFalse(rooms.isAnythingOn)
    }

    @Test
    fun `one lamp is not called lamps`() {
        rooms.everythingOff()
        rooms.switchLamp(Room.Entry, true)

        assertEquals("1 lamp on", rooms.lamps)
    }

    @Test
    fun `a lamp that a finger slides down to nothing comes back as bright as it was before`() {
        listOf(0.5f, 0.3f, 0.1f, 0.02f, 0f).forEach { rooms.dim(Room.Kitchen, it) }
        rooms.keepBrightness(Room.Kitchen)

        rooms.switchLamp(Room.Kitchen, true)

        assertEquals(0.6f, lamp(Room.Kitchen).brightness)
    }

    @Test
    fun `a lamp comes back with the brightness somebody last settled on`() {
        listOf(0.5f, 0.3f).forEach { rooms.dim(Room.Kitchen, it) }
        rooms.keepBrightness(Room.Kitchen)
        listOf(0.1f, 0f).forEach { rooms.dim(Room.Kitchen, it) }
        rooms.keepBrightness(Room.Kitchen)

        rooms.switchLamp(Room.Kitchen, true)

        assertEquals(0.3f, lamp(Room.Kitchen).brightness)
    }
}
