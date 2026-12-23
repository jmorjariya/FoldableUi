package com.example.foldableui.ui.fold

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HingeFoldTest {

    @Test
    fun `bending the device folds the paper`() {
        assertEquals("flat", 0f, foldForHinge(180f), 0f)
        assertEquals("nearly flat is still flat", 0f, foldForHinge(172f), 0f)
        assertEquals("half way", 0.5f, foldForHinge(132.5f), 0.01f)
        assertEquals("a right angle is a finished crane", 1f, foldForHinge(90f), 0f)
    }

    @Test
    fun `paper on the display is as open as the device, and lies flat on the cover of a closed one`() {
        assertEquals("flat", 1f, openForHinge(180f), 0f)
        assertEquals("half way", 0.5f, openForHinge(132.5f), 0.01f)
        assertEquals("a right angle", 0f, openForHinge(90f), 0f)
        assertEquals("nearly closed", 0f, openForHinge(45f), 0f)
        assertEquals("closed", 1f, openForHinge(0f), 0f)
        assertEquals("closed, by a sensor that is not quite right", 1f, openForHinge(6f), 0f)
    }

    @Test
    fun `the paper never jumps while the hinge moves`() {
        val steps = (0..180).map { openForHinge(it.toFloat()) }

        assertTrue(steps.zipWithNext().all { (before, after) -> abs(after - before) < 0.05f })
    }

    @Test
    fun `a device folded backwards counts as flat`() {
        assertEquals(0f, foldForHinge(320f), 0f)
    }
}
