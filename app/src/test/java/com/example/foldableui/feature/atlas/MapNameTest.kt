package com.example.foldableui.feature.atlas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val STATUS_BAR = 100f

class MapNameTest {

    private val size = Size(width = 80f, height = 20f)

    private fun MapName.shownAt(y: Float) = shareShown(middle = y, size, statusBar = STATUS_BAR)

    @Test
    fun `a name fades before it gets under the status bar`() {
        val river = MapName("Kamo", Offset.Zero)

        assertEquals("far below it", 1f, river.shownAt(300f), 0f)
        assertEquals("touching it", 0f, river.shownAt(STATUS_BAR + size.height / 2), 0f)
        assertEquals("above it", 0f, river.shownAt(20f), 0f)
        assertTrue("close to it", river.shownAt(STATUS_BAR + size.height) in 0.1f..0.9f)
    }

    @Test
    fun `a name that stands upright reaches up further`() {
        val upright = MapName("Imperial Palace", Offset.Zero, degrees = -90f)

        assertEquals(0f, upright.shownAt(STATUS_BAR + size.width / 2), 0.001f)
        assertEquals(1f, upright.shownAt(STATUS_BAR + size.width * 1.5f), 0f)
    }
}
