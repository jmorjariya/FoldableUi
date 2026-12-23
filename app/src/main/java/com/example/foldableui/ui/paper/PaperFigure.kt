package com.example.foldableui.ui.paper

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Figures are drawn on a square this many units wide. */
const val GRID = 100f

/** The square is creased into this many facets, and every figure is folded from exactly those. */
const val SLOT_COUNT = 16

private const val CORNERS = 4
private const val LEAN = 0.8f

/**
 * One flat plane of folded paper. Triangles repeat their last corner so that any facet can turn into
 * any other. [tone] is how much light it catches from -1 to 1, [backness] which side of the paper shows.
 */
@Immutable
class Facet(val corners: List<Offset>, val tone: Float, val backness: Float) {

    init {
        require(corners.size == CORNERS) { "A facet has $CORNERS corners, got ${corners.size}" }
    }

    val centre: Offset = corners.reduce(Offset::plus) / CORNERS.toFloat()

    val area: Float = abs(
        corners.indices.sumOf { i ->
            val a = corners[i]
            val b = corners[(i + 1) % CORNERS]
            (a.x * b.y - b.x * a.y).toDouble()
        },
    ).toFloat() / 2f

    /** Tone once the light has swung round by [light] radians. */
    fun litBy(light: Float): Float {
        val lean = (centre.x / GRID - 0.5f) * 2f * LEAN
        return (tone * cos(light) + lean * sin(light)).coerceIn(-1f, 1f)
    }

    /** Two halves of this facet, creased across its longer side. */
    fun split(): Pair<Facet, Facet> {
        val (a, b, c, d) = corners
        val alongAB = (b - a).getDistance() + (d - c).getDistance()
        val alongBC = (c - b).getDistance() + (a - d).getDistance()
        return if (alongAB >= alongBC) {
            val top = lerp(a, b, 0.5f)
            val bottom = lerp(c, d, 0.5f)
            withCorners(listOf(a, top, bottom, d)) to withCorners(listOf(top, b, c, bottom))
        } else {
            val right = lerp(b, c, 0.5f)
            val left = lerp(d, a, 0.5f)
            withCorners(listOf(a, b, right, left)) to withCorners(listOf(left, right, c, d))
        }
    }

    /** The same facet with its corners listed in the order that moves least when it becomes [target]. */
    fun alignedTo(target: Facet): Facet {
        val turns = corners.indices.map { corners.drop(it) + corners.take(it) }
        val best = (turns + turns.map { it.reversed() }).minBy { candidate ->
            candidate.zip(target.corners) { p, q -> (p - q).getDistanceSquared() }.sum()
        }
        return Facet(best, tone, backness)
    }

    private fun withCorners(points: List<Offset>) = Facet(points, tone, backness)
}

/** An origami figure. Later [facets] lie on top of earlier ones. */
@Immutable
class PaperFigure(val facets: List<Facet>) {

    private val pieces: List<Facet> by lazy { facets.creasedInto(SLOT_COUNT) }

    /** For each piece in painting order, the facet of the square it is folded from. */
    val paintOrder: List<Int> by lazy { nearestSlots(pieces) }

    /** One facet per facet of the square, in the square's order. */
    val slots: List<Facet> by lazy {
        val pieceOf = paintOrder.withIndex().associate { (piece, slot) -> slot to pieces[piece] }
        squareFacets.mapIndexed { slot, flat -> pieceOf.getValue(slot).alignedTo(flat) }
    }
}

/** The sheet part-way between two figures: [from] at 0, [to] at 1. */
fun facetsBetween(from: PaperFigure, to: PaperFigure, progress: Float): List<Facet> = when {
    progress <= 0f -> from.facets
    progress >= 1f -> to.facets
    else -> (if (progress < 0.5f) from else to).paintOrder.map { slot ->
        blend(from.slots[slot], to.slots[slot], progress)
    }
}

private fun blend(from: Facet, to: Facet, progress: Float) = Facet(
    corners = from.corners.zip(to.corners) { p, q -> lerp(p, q, progress) },
    tone = lerp(from.tone, to.tone, progress),
    backness = lerp(from.backness, to.backness, progress),
)

/** Keeps halving the largest facet, in place, until there are [count]. */
private tailrec fun List<Facet>.creasedInto(count: Int): List<Facet> {
    require(size in 1..count) { "A figure needs 1 to $count facets, got $size" }
    if (size == count) return this
    val largest = indices.maxBy { this[it].area }
    val (first, second) = this[largest].split()
    return (take(largest) + first + second + drop(largest + 1)).creasedInto(count)
}

/** Pairs every piece with a facet of the square, closest pairs first. */
private fun nearestSlots(pieces: List<Facet>): List<Int> {
    val byDistance = pieces.indices.flatMap { piece ->
        squareFacets.indices.map { slot -> piece to slot }
    }.sortedBy { (piece, slot) -> (pieces[piece].centre - squareFacets[slot].centre).getDistanceSquared() }
    val pairs = byDistance.fold(emptyMap<Int, Int>()) { taken, (piece, slot) ->
        if (piece in taken || taken.containsValue(slot)) taken else taken + (piece to slot)
    }
    return pieces.indices.map(pairs::getValue)
}

private const val SQUARE_INSET = 8f
private val squareTones = listOf(0.3f, -0.12f, -0.3f, 0.12f)

/** A flat square with the crease pattern every folder starts from: midlines and both diagonals. */
internal val squareFacets: List<Facet> = run {
    val half = (GRID - 2 * SQUARE_INSET) / 2
    listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1).flatMap { (column, row) ->
        val topLeft = Offset(SQUARE_INSET + column * half, SQUARE_INSET + row * half)
        val ring = listOf(Offset(0f, 0f), Offset(half, 0f), Offset(half, half), Offset(0f, half)).map { topLeft + it }
        val middle = topLeft + Offset(half / 2, half / 2)
        ring.indices.map { i ->
            Facet(listOf(ring[i], ring[(i + 1) % ring.size], middle, middle), squareTones[i], 0f)
        }
    }
}
