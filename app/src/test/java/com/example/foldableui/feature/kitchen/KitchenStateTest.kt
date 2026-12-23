package com.example.foldableui.feature.kitchen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KitchenStateTest {

    private val kitchen = KitchenState()

    private fun amounts() = nasuDengaku.ingredients.map { it.amountFor(kitchen.servings) }

    @Test
    fun `amounts follow the number of servings`() {
        assertEquals(listOf("2", "3 tbsp", "1 tbsp", "1 tbsp", "1 tbsp", "1 tbsp", "1 tsp"), amounts())

        kitchen.servings = 1
        assertEquals(listOf("1", "1½ tbsp", "½ tbsp", "½ tbsp", "½ tbsp", "½ tbsp", "½ tsp"), amounts())

        kitchen.servings = 5
        assertEquals("7½ tbsp", amounts()[1])
    }

    @Test
    fun `a step names what it needs, in the right amounts`() {
        assertEquals("2 aubergines", kitchen.needed(0))
        assertEquals("3 tbsp white miso, 1 tbsp mirin, 1 tbsp sake, 1 tbsp sugar", kitchen.needed(2))
        assertEquals("", kitchen.needed(3))

        kitchen.servings = 1
        assertEquals("1 aubergine", kitchen.needed(0))
    }

    @Test
    fun `dinner is ready in 35 minutes, and sooner with every step`() {
        assertEquals(35, kitchen.minutesLeft)

        kitchen.next()
        assertEquals(27, kitchen.minutesLeft)

        kitchen.startOrPause()
        kitchen.advance(61f)
        assertEquals(26, kitchen.minutesLeft)
    }

    @Test
    fun `the timer runs down to nothing and stops there`() {
        kitchen.startOrPause()
        assertTrue(kitchen.isRunning)

        kitchen.advance(4 * 60f)
        assertEquals(0.5f, kitchen.share, 0.001f)

        kitchen.advance(5 * 60f)
        assertEquals(0f, kitchen.remaining)
        assertTrue(kitchen.isTimeUp)
        assertFalse(kitchen.isRunning)
    }

    @Test
    fun `no time passes while the timer is paused`() {
        kitchen.startOrPause()
        kitchen.startOrPause()

        kitchen.advance(30f)

        assertEquals(8 * 60f, kitchen.remaining)
    }

    @Test
    fun `one more minute can be added, and starts at once when the time was already up`() {
        kitchen.addMinute()
        assertEquals(9 * 60f, kitchen.remaining)
        assertEquals(1f, kitchen.share)
        assertFalse(kitchen.isRunning)

        kitchen.startOrPause()
        kitchen.advance(9 * 60f)
        kitchen.addMinute()
        assertEquals(60f, kitchen.remaining)
        assertEquals(1f, kitchen.share)
        assertTrue(kitchen.isRunning)
    }

    @Test
    fun `every step sets its own time and waits to be started`() {
        kitchen.startOrPause()
        kitchen.next()

        assertEquals("Roast", kitchen.step.title)
        assertEquals(15 * 60f, kitchen.remaining)
        assertFalse(kitchen.isRunning)
    }

    @Test
    fun `dinner is served after the last step, and can be cooked again`() {
        repeat(nasuDengaku.steps.size) { kitchen.next() }
        assertTrue(kitchen.isServed)
        assertEquals(0, kitchen.minutesLeft)
        assertEquals(nasuDengaku.steps.indices.toList(), nasuDengaku.steps.indices.filter(kitchen::isDone))

        kitchen.next()
        assertFalse(kitchen.isServed)
        assertEquals(0, kitchen.index)
    }

    @Test
    fun `going back stops at the first step, and brings back a served dinner's last one`() {
        kitchen.back()
        assertEquals(0, kitchen.index)

        repeat(nasuDengaku.steps.size) { kitchen.next() }
        kitchen.back()
        assertFalse(kitchen.isServed)
        assertEquals(nasuDengaku.steps.lastIndex, kitchen.index)
    }

    @Test
    fun `once the last time is up, dinner is ready to serve`() {
        kitchen.goTo(nasuDengaku.steps.lastIndex)
        kitchen.startOrPause()

        kitchen.advance(3 * 60f)

        assertEquals("ready to serve", kitchen.ready)
    }

    @Test
    fun `the tile on Today tells how dinner is getting on`() {
        assertEquals("tonight, ready in 35 minutes", kitchen.progress)

        kitchen.next()
        assertEquals("roast, ready in 27 minutes", kitchen.progress)

        repeat(4) { kitchen.next() }
        assertEquals("on the table", kitchen.progress)
        assertEquals("on the table", kitchen.ready)
    }

    @Test
    fun `choosing the step that is already on leaves its timer alone`() {
        kitchen.startOrPause()
        kitchen.advance(60f)

        kitchen.goTo(kitchen.index)

        assertEquals(7 * 60f, kitchen.remaining)
        assertTrue(kitchen.isRunning)
    }
}
