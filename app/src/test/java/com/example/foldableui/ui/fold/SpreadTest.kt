package com.example.foldableui.ui.fold

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.horizontalHinge
import com.example.foldableui.testing.verticalHinge
import org.junit.Assert.assertEquals
import org.junit.Test

class SpreadTest {

    @Test
    fun `phones and cover screens show a single page`() {
        listOf(TestWindow.NarrowCover, TestWindow.GalaxyS26Ultra, TestWindow.Pixel10Pro).forEach {
            assertEquals(it.name, Spread.Single, spreadFor(it.size, it.hinge))
        }
    }

    @Test
    fun `an unfolded device shows facing pages that meet on the crease`() {
        assertEquals(Spread.Facing(426.dp, 0.dp), spreadFor(TestWindow.Unfolded.size, TestWindow.Unfolded.hinge))
        assertEquals(Spread.Facing(426.dp, 0.dp), spreadFor(TestWindow.Book.size, TestWindow.Book.hinge))
    }

    @Test
    fun `a wide window without a hinge splits down the middle`() {
        assertEquals(Spread.Facing(640.dp, 0.dp), spreadFor(DpSize(1280.dp, 800.dp), hinge = null))
    }

    @Test
    fun `a gap between two displays becomes the gutter`() {
        val hinge = verticalHinge(400.dp, 700.dp, isHalfOpen = false, gap = 34.dp)

        assertEquals(Spread.Facing(400.dp, 34.dp), spreadFor(DpSize(834.dp, 700.dp), hinge))
    }

    @Test
    fun `tabletop posture stacks the pages on large and small foldables`() {
        assertEquals(Spread.Stacked(425.dp, 0.dp), spreadFor(TestWindow.Tabletop.size, TestWindow.Tabletop.hinge))
        assertEquals(Spread.Stacked(480.dp, 0.dp), spreadFor(TestWindow.FlipTabletop.size, TestWindow.FlipTabletop.hinge))
    }

    @Test
    fun `a flat horizontal crease does not split a phone`() {
        val flat = horizontalHinge(480.dp, 412.dp, isHalfOpen = false)

        assertEquals(Spread.Single, spreadFor(DpSize(412.dp, 960.dp), flat))
    }

    @Test
    fun `the dock is at the thumb on phones and tabletops and at the side when unfolded`() {
        fun dock(window: TestWindow) = foldEnvironment(window.size, window.hinge, hasDock = true).dock

        assertEquals(DockSide.Bottom, dock(TestWindow.GalaxyS26Ultra))
        assertEquals(DockSide.Bottom, dock(TestWindow.Tabletop))
        assertEquals(DockSide.Start, dock(TestWindow.Unfolded))
        assertEquals(DockSide.None, foldEnvironment(TestWindow.Unfolded.size, null, hasDock = false).dock)
    }

    @Test
    fun `where two pages are narrow the dock lies under the first one and leaves both as wide as they are`() {
        val bars = PageInsets(top = 30.dp, bottom = 20.dp)
        val environment = foldEnvironment(TestWindow.NarrowUnfolded.size, TestWindow.NarrowUnfolded.hinge, hasDock = true, bars)

        assertEquals(DockSide.Bottom, environment.dock)
        assertEquals(Spread.Facing(336.5.dp, 0.dp), environment.spread)
        val (first, second) = environment.pageInsets
        assertEquals(bars.bottom + DockHeight + DockGap * 2, first.bottom)
        assertEquals(bars.bottom, second.bottom)
    }

    @Test
    fun `the side dock narrows the left page so the gutter stays on the crease`() {
        val environment = foldEnvironment(TestWindow.Unfolded.size, TestWindow.Unfolded.hinge, hasDock = true)

        assertEquals(Spread.Facing(426.dp - RailWidth, 0.dp), environment.spread)
    }
}
