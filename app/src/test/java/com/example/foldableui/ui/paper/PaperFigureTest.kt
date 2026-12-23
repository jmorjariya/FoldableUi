package com.example.foldableui.ui.paper

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PaperFigureTest {

    @Test
    fun `every figure stays inside the sheet it is folded from`() {
        Figures.all.forEach { (name, figure) ->
            val corners = figure.facets.flatMap { it.corners }
            assertTrue(name, corners.all { it.x in 0f..GRID && it.y in 0f..GRID })
        }
    }

    @Test
    fun `every figure uses the whole square so any two can morph`() {
        Figures.all.forEach { (name, figure) -> assertEquals(name, SLOT_COUNT, figure.slots.size) }
        assertEquals(SLOT_COUNT, Figures.Square.slots.size)
    }

    @Test
    fun `morphing starts as the first figure and ends as the second`() {
        val start = facetsBetween(Figures.Square, Figures.Crane, 0f)
        val end = facetsBetween(Figures.Square, Figures.Crane, 1f)

        assertEquals(Figures.Square.area(), start.area(), AREA_TOLERANCE)
        assertEquals(Figures.Crane.area(), end.area(), AREA_TOLERANCE)
    }

    @Test
    fun `halfway through a morph every corner is between its start and its end`() {
        val from = Figures.Square.slots
        val to = Figures.Fox.slots
        val middle = facetsBetween(Figures.Square, Figures.Fox, 0.5f).flatMap { it.corners }.toSet()

        val expected = from.zip(to).flatMap { (a, b) ->
            a.corners.zip(b.corners) { p, q -> Offset((p.x + q.x) / 2, (p.y + q.y) / 2) }
        }.toSet()
        assertEquals(expected, middle)
    }

    @Test
    fun `splitting a facet covers exactly the same paper`() {
        val facet = Facet(listOf(Offset(0f, 0f), Offset(80f, 0f), Offset(80f, 30f), Offset(0f, 30f)), 0.2f, 0f)

        val (left, right) = facet.split()

        assertEquals(facet.area, left.area + right.area, AREA_TOLERANCE)
        assertEquals(left.area, right.area, AREA_TOLERANCE)
    }

    @Test
    fun `turning the light changes how a facet is lit but never past full light or shade`() {
        val facet = Figures.Crane.facets.first()

        val lit = (0..12).map { facet.litBy(it * 0.5f) }

        assertTrue(lit.distinct().size > 1)
        assertTrue(lit.all { abs(it) <= 1f })
    }

    private fun PaperFigure.area() = facets.area()
    private fun List<Facet>.area() = sumOf { it.area.toDouble() }.toFloat()

    private companion object {
        const val AREA_TOLERANCE = 0.5f
    }
}
