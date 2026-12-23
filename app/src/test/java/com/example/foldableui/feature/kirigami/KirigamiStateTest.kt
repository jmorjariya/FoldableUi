package com.example.foldableui.feature.kirigami

import androidx.compose.ui.geometry.Offset
import com.example.foldableui.ui.fold.foldForHinge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KirigamiStateTest {

    private val kirigami = KirigamiState()
    private val hole = punch(Offset(0.5f, 0.5f), wedgeOf(12))
    private val other = punch(Offset(0.2f, 0.8f), wedgeOf(12))

    @Test
    fun `it opens with a finished pattern that nothing has been done to`() {
        assertEquals("First snow", kirigami.design.name)
        assertTrue(kirigami.design.cuts.isNotEmpty())
        assertFalse(kirigami.canUndo)
        assertFalse(kirigami.canRedo)
    }

    @Test
    fun `a cut can be undone and done again`() {
        val before = kirigami.design

        kirigami.cut(hole)
        assertEquals(before.cuts + hole, kirigami.design.cuts)
        assertEquals("Your own cut", kirigami.design.name)

        kirigami.undo()
        assertEquals(before, kirigami.design)

        kirigami.redo()
        assertEquals(before.cuts + hole, kirigami.design.cuts)
    }

    @Test
    fun `after a new cut there is nothing left to redo`() {
        kirigami.cut(hole)
        kirigami.undo()

        kirigami.cut(other)

        assertFalse(kirigami.canRedo)
        assertEquals(other, kirigami.design.cuts.last())
    }

    @Test
    fun `a new sheet has no cuts, and undo brings the old one back`() {
        val before = kirigami.design

        kirigami.newSheet()
        assertTrue(kirigami.design.cuts.isEmpty())

        kirigami.undo()
        assertEquals(before, kirigami.design)
    }

    @Test
    fun `patterns follow one another and come round again`() {
        val first = kirigami.design.name
        val names = generateSequence { kirigami.nextPattern(); kirigami.design.name }.take(patterns.size).toList()

        assertEquals(patterns.size, names.toSet().size)
        assertEquals(first, names.last())
    }

    @Test
    fun `folding it another way keeps the cuts`() {
        val cuts = kirigami.design.cuts

        kirigami.fold(layers = 8)

        assertEquals(8, kirigami.design.layers)
        assertEquals(cuts, kirigami.design.cuts)
    }

    @Test
    fun `only more than a single cut makes it another sheet`() {
        val before = kirigami.design

        kirigami.cut(hole)
        assertFalse(kirigami.design.isAnotherSheetThan(before))
        assertFalse(before.isAnotherSheetThan(kirigami.design))

        kirigami.newSheet()
        assertTrue(kirigami.design.isAnotherSheetThan(before))
    }

    @Test
    fun `it says how it is folded and cut`() {
        assertEquals("12 layers, ${kirigami.design.cuts.size} cuts", kirigami.design.summary)
        assertEquals("8 layers, not cut yet", Design("", layers = 8, cuts = emptyList()).summary)
        assertEquals("8 layers, 1 cut", Design("", layers = 8, cuts = listOf(hole)).summary)
    }

    @Test
    fun `the paper follows the hinge, but only once that has moved`() {
        kirigami.bend(100f)
        assertEquals("the first reading only tells how the device is held", 1f, kirigami.open, 0f)

        kirigami.bend(95f)
        assertEquals(0f, kirigami.open, 0f)

        kirigami.bend(175f)
        assertEquals(1f, kirigami.open, 0f)
    }

    @Test
    fun `on the cover of a closed device the sheet lies open`() {
        listOf(180f, 90f).forEach(kirigami::bend)
        assertEquals(0f, kirigami.open, 0f)

        kirigami.bend(0f)
        assertEquals(1f, kirigami.open, 0f)
    }

    @Test
    fun `a hinge that only trembles does not take the sheet out of a hand`() {
        kirigami.bend(95f)
        kirigami.pullOpen(1f)

        listOf(94f, 96f, 95f).forEach(kirigami::bend)
        assertEquals(1f, kirigami.open, 0f)

        kirigami.bend(110f)
        assertEquals(1f - foldForHinge(110f), kirigami.open)
        kirigami.bend(111f)
        assertEquals(1f - foldForHinge(111f), kirigami.open)

        kirigami.pullOpen(0.8f)
        kirigami.bend(112f)
        assertEquals(0.8f, kirigami.open, 0f)
    }
}

class CutTest {

    private val wedge = wedgeOf(8)

    @Test
    fun `a punched hole is round, and as large everywhere`() {
        listOf(Offset(0.5f, 0.25f), Offset(0.9f, 0.9f)).forEach { middle ->
            val hole = punch(middle, wedge)
            val reach = hole.outline.map { (wedge.place(it) - wedge.place(middle)).getDistance() }

            assertEquals(reach.min(), reach.max(), 0.001f)
            assertNotEquals(0f, reach.min())
        }
    }

    @Test
    fun `a stroke cuts out what it goes around`() {
        val around = listOf(Offset(0.2f, 0.3f), Offset(0.8f, 0.3f), Offset(0.8f, 0.7f), Offset(0.2f, 0.7f))

        assertNotNull(cutAlong(around, wedge))
        assertEquals(around, cutAlong(around, wedge)?.outline)
    }

    @Test
    fun `a stroke that goes around nothing leaves a slit, pointed at both ends`() {
        val straight = listOf(Offset(0.5f, 0.2f), Offset(0.5f, 0.6f), Offset(0.5f, 0.9f))

        val slit = requireNotNull(cutAlong(straight, wedge))

        val corners = slit.outline.map(wedge::place)
        assertEquals("starts where the stroke does", -0.2f, corners.maxOf { it.y }, 0.001f)
        assertEquals("ends where it does", -0.9f, corners.minOf { it.y }, 0.001f)
        assertEquals("is as wide on both sides", 0f, corners.maxOf { it.x } + corners.minOf { it.x }, 0.001f)
        assertTrue("is narrow, but can be seen", corners.maxOf { it.x } in 0.01f..0.03f)
        assertTrue(slit.removesPaper(others = emptyList(), wedge))
    }

    @Test
    fun `scissors that have hardly moved do not cut`() {
        assertNull(cutAlong(listOf(Offset(0.2f, 0.3f)), wedge))
        assertNull(cutAlong(listOf(Offset(0.5f, 0.3f), Offset(0.5f, 0.31f)), wedge))
    }

    @Test
    fun `cutting through the air or through a hole takes nothing away`() {
        val hole = punch(Offset(0.5f, 0.5f), wedge)

        assertTrue(hole.removesPaper(others = emptyList(), wedge))
        assertFalse("there is already a hole", hole.removesPaper(others = listOf(hole), wedge))
        assertFalse("beside the paper", punch(Offset(1.6f, 0.9f), wedge).removesPaper(others = emptyList(), wedge))
        assertTrue("reaches in from outside", punch(Offset(1f, 0.9f), wedge).removesPaper(others = emptyList(), wedge))
    }

    @Test
    fun `a stroke around the tip takes the tip off and nothing else`() {
        val around = listOf(Offset(-0.2f, -0.2f), Offset(0.2f, -0.2f), Offset(0.2f, 0.1f), Offset(-0.2f, 0.1f))
        val stroke = requireNotNull(cutAlong(around.map(wedge::pointAt), wedge))

        assertTrue(stroke.removesPaper(others = emptyList(), wedge))
        assertFalse("the tip is gone", punch(Offset(0.5f, 0.1f), wedge).removesPaper(others = listOf(stroke), wedge))
        assertTrue("the rest is not", punch(Offset(0.5f, 0.4f), wedge).removesPaper(others = listOf(stroke), wedge))
    }

    @Test
    fun `every cut of every pattern takes some paper away`() = patterns.forEach { pattern ->
        val wedge = wedgeOf(pattern.layers)
        pattern.cuts.forEachIndexed { index, cut ->
            assertTrue("${pattern.name}, cut $index has a corner nowhere", cut.outline.all { it.x.isFinite() && it.y.isFinite() })
            assertTrue("${pattern.name}, cut $index", cut.removesPaper(others = pattern.cuts - cut, wedge))
        }
    }
}
