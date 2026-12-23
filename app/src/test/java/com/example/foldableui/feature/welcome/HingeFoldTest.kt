package com.example.foldableui.feature.welcome

import org.junit.Assert.assertEquals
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
    fun `a device folded backwards counts as flat`() {
        assertEquals(0f, foldForHinge(320f), 0f)
    }
}
