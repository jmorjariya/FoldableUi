package com.example.foldableui.app

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class PackGridTest {

    @Test
    fun `the grid takes the shape of the page it is given`() {
        assertEquals("tall page", 3, columnsFor(DpSize(386.dp, 740.dp), 12))
        assertEquals("half a phone", 4, columnsFor(DpSize(372.dp, 330.dp), 12))
        assertEquals("tabletop", 6, columnsFor(DpSize(840.dp, 300.dp), 12))
    }
}
