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
    fun `folding starts as a flat square and ends as the figure`() {
        assertEquals(Figures.Square.facets, facetsBetween(Figures.Square, Figures.Crane, 0f))
        assertEquals(Figures.Crane.facets, facetsBetween(Figures.Square, Figures.Crane, 1f))
        assertEquals(Figures.Fox.facets, facetsBetween(Figures.Crane, Figures.Fox, 1f))
    }

    @Test
    fun `the sheet is folded in half and then in half again`() {
        val flat = Figures.Square.facets.extent()

        val once = facetsBetween(Figures.Square, Figures.Crane, PACKED / 2).extent()
        val twice = facetsBetween(Figures.Square, Figures.Crane, PACKED).extent()

        assertEquals("half as wide", flat.x / 2, once.x, TOLERANCE)
        assertEquals("just as tall", flat.y, once.y, TOLERANCE)
        val quarterStandingOnItsCorner = flat.x / 2 * SQUARE_ROOT_OF_2
        assertEquals(quarterStandingOnItsCorner, twice.x, TOLERANCE)
        assertEquals(quarterStandingOnItsCorner, twice.y, TOLERANCE)
    }

    @Test
    fun `corners that meet in a figure stay together while it opens`() {
        Figures.all.forEach { (name, figure) ->
            listOf(0.1f, 0.4f, 0.8f).forEach { step ->
                val opening = facetsBetween(Figures.Square, figure, PACKED + (1f - PACKED) * step)
                val moved = opening.takeLast(figure.facets.size)
                val places = figure.facets.zip(moved).flatMap { (before, after) -> before.corners.zip(after.corners) }

                val torn = places.groupBy({ it.first }, { it.second }).filterValues { it.toSet().size > 1 }
                assertTrue("$name tears at $step: $torn", torn.isEmpty())
            }
        }
    }

    @Test
    fun `one figure turns into another through the same small packet`() {
        val packet = facetsBetween(Figures.Square, Figures.Crane, PACKED).extent()

        val middle = facetsBetween(Figures.Crane, Figures.Fox, 0.5f).extent()

        assertEquals(packet.x, middle.x, TOLERANCE)
        assertEquals(packet.y, middle.y, TOLERANCE)
    }

    @Test
    fun `turning the light changes how a facet is lit but never past full light or shade`() {
        val facet = Figures.Crane.facets.first()

        val lit = (0..12).map { facet.litBy(it * 0.5f) }

        assertTrue(lit.distinct().size > 1)
        assertTrue(lit.all { abs(it) <= 1f })
    }

    private fun List<Facet>.extent(): Offset {
        val corners = flatMap { it.corners }
        return Offset(
            corners.maxOf { it.x } - corners.minOf { it.x },
            corners.maxOf { it.y } - corners.minOf { it.y },
        )
    }

    private companion object {
        const val TOLERANCE = 0.2f
        const val SQUARE_ROOT_OF_2 = 1.41421f
    }
}
