package com.example.foldableui.feature.move

import androidx.lifecycle.SavedStateHandle
import com.example.foldableui.app.OrimeViewModel
import com.example.foldableui.feature.move.WalkStage.CountingDown
import com.example.foldableui.feature.move.WalkStage.Paused
import com.example.foldableui.feature.move.WalkStage.Resting
import com.example.foldableui.feature.move.WalkStage.Walking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveStateTest {

    private val move = MoveState()

    @Test
    fun `it opens on the steps, with the fox at the summit`() {
        assertEquals(Measure.Steps, move.chosen)
        assertEquals("Summit", move.stop.name)
        assertEquals(14_208, move.count(Measure.Steps))
    }

    @Test
    fun `it says how far each goal is away or behind`() {
        assertEquals("steps, 2,208 past your goal", move.remark(Measure.Steps))
        assertEquals("floors, 16 to go", move.remark(Measure.Floors))
        assertEquals("minutes on your feet, 19 to go", move.remark(Measure.Minutes))
    }

    @Test
    fun `reaching a goal exactly is worth saying`() {
        walkFor(19 * 60f)

        assertEquals("minutes on your feet, goal reached", move.remark(Measure.Minutes))
    }

    @Test
    fun `a walk begins once it has counted down from three`() {
        move.startOrPause()
        assertEquals(CountingDown, move.stage)
        assertEquals(3, move.countdown)

        move.advance(1.1f)
        assertEquals(2, move.countdown)
        move.advance(1f)
        assertEquals(1, move.countdown)
        assertEquals("nothing is counted yet", 14_208, move.count(Measure.Steps))

        move.advance(1f)
        assertEquals(Walking, move.stage)
    }

    @Test
    fun `time the app spent in the background counts as well`() {
        move.startOrPause()

        move.advance(63f)

        assertEquals(Walking, move.stage)
        assertEquals(60f, move.walked, 0.001f)
    }

    @Test
    fun `walking adds steps and minutes, but no floors`() {
        walkFor(60f)

        assertEquals(14_208 + 108, move.count(Measure.Steps))
        assertEquals(131 + 1, move.count(Measure.Minutes))
        assertEquals(64, move.count(Measure.Floors))
        assertEquals(0.08f, move.distance, 0.01f)
    }

    @Test
    fun `a paused walk stands still and goes on without counting down again`() {
        walkFor(60f)
        move.startOrPause()
        assertEquals(Paused, move.stage)
        assertFalse(move.isRunning)

        move.advance(30f)
        assertEquals(60f, move.walked, 0.001f)

        move.startOrPause()
        assertEquals(Walking, move.stage)
        assertTrue(move.isRunning)
    }

    @Test
    fun `calling the countdown off leaves the day as it was`() {
        move.startOrPause()
        move.advance(1f)

        move.startOrPause()

        assertEquals(Resting, move.stage)
        assertEquals(14_208, move.count(Measure.Steps))
        move.startOrPause()
        assertEquals("the next one starts from the top", 3, move.countdown)
    }

    @Test
    fun `a finished walk stays in the day, and the next one adds to it`() {
        walkFor(90f)
        move.finish()

        assertEquals(Resting, move.stage)
        assertEquals(0f, move.walked, 0f)
        assertEquals(14_208 + 162, move.count(Measure.Steps))
        assertEquals("0.12 km in 1:30 added to your day", move.noteOn(Resting))

        walkFor(90f)
        assertEquals("one and a half minutes twice are three", 131 + 3, move.count(Measure.Minutes))
    }

    @Test
    fun `there is nothing to finish while resting`() {
        val note = move.noteOn(Resting)

        move.finish()
        move.advance(100f)

        assertEquals(note, move.noteOn(Resting))
        assertEquals(14_208, move.count(Measure.Steps))
    }

    @Test
    fun `there is a next and a previous stop, except at the ends`() {
        move.share = 0f
        assertNull(move.previousStop)
        assertEquals("Thousand gates", move.nextStop?.name)

        move.share = 0.5f
        assertEquals("Crossroads", move.previousStop?.name)
        assertEquals("Summit", move.nextStop?.name)

        move.share = climb.stops.last().share
        assertNull(move.nextStop)
    }

    @Test
    fun `Today shows the steps of the walk that is going on`() {
        val model = OrimeViewModel(SavedStateHandle())
        model.move.startOrPause()
        model.move.advance(63f)

        assertEquals(14_208 + 108, model.glance.steps)
        assertEquals("steps, 2,316 past your goal", model.glance.stepsNote)
    }

    private fun walkFor(seconds: Float) {
        move.startOrPause()
        move.advance(3f + seconds)
    }
}
