package com.example.foldableui.feature.welcome

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WelcomeStateTest {

    private val state = WelcomeState()

    private suspend fun hinge(vararg degrees: Float) = degrees.forEach { state.bend(it) }

    @Test
    fun `bending a flat device folds the paper along with it`() = runTest {
        hinge(180f, 132.5f)
        assertEquals(0.5f, state.progress, 0.01f)
        assertFalse(state.isFolded)

        hinge(90f)
        assertEquals(1f, state.progress, 0f)
        assertTrue(state.isFolded)
    }

    @Test
    fun `on a closed or half open device the paper starts out flat`() = runTest {
        hinge(0f)
        assertEquals("closed", 0f, state.progress, 0f)

        hinge(90f, 88f)
        assertEquals("half open", 0f, state.progress, 0f)
        assertFalse(state.isFolded)
    }

    @Test
    fun `opening the device leaves the paper flat, and from then on bending folds it`() = runTest {
        hinge(0f, 60f, 120f)
        assertFalse(state.canBend)

        hinge(180f)
        assertEquals(0f, state.progress, 0f)
        assertTrue(state.canBend)

        hinge(120f, 80f)
        assertTrue(state.isFolded)
    }
}
