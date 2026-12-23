package com.example.foldableui.ui.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTest {

    /**
     * The last frame of an animation can fall a few nanoseconds short of its end: 63 frames of
     * 16,666,666 ns are 0.99999996 of 1050 ms. Compose finds no solution there for some curves,
     * and throws.
     */
    @Test
    fun `no curve breaks off just before its end or just after its beginning`() {
        val ends = generateSequence(1f, Math::nextDown).take(FLOATS)
        val beginnings = generateSequence(0f, Math::nextUp).take(FLOATS)

        curves.forEach { (name, curve) ->
            val gaps = (ends + beginnings).filter { runCatching { curve.transform(it) }.isFailure }.toList()

            assertEquals("$name has no value at", emptyList<Float>(), gaps)
        }
    }

    @Test
    fun `every curve leads from the beginning to the end`() = curves.forEach { (name, curve) ->
        assertEquals("$name at its beginning", 0f, curve.transform(0f), 0f)
        assertEquals("$name at its end", 1f, curve.transform(1f), 0f)
        assertTrue("$name goes backwards", (0..100).map { curve.transform(it / 100f) }.zipWithNext().all { (one, next) -> one <= next })
    }

    private companion object {
        const val FLOATS = 4096
        val curves = mapOf("Unfold" to Motion.Unfold, "TakeOff" to Motion.TakeOff)
    }
}
