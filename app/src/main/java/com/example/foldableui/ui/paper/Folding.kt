package com.example.foldableui.ui.paper

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** How far through folding a figure the sheet has become a small packet, about to be opened out. */
const val PACKED = 0.42f

private const val MARGIN = 8f
private const val HALF = GRID / 2 - MARGIN
private const val QUARTER_TURN = 45f
private val middle = Offset(GRID / 2, GRID / 2)

/** The packet is a quarter of the sheet standing on its corner; this is its centre to its corner. */
private val packetReach = HALF / sqrt(2f)

private val creaseTones = listOf(0.3f, -0.12f, -0.3f, 0.12f)

/** A quarter of the flat sheet, creased along its diagonals. */
private class Quarter(val isLeft: Boolean, val isTop: Boolean) {
    val facets: List<Facet> = run {
        val topLeft = Offset(if (isLeft) MARGIN else GRID / 2, if (isTop) MARGIN else GRID / 2)
        val ring = listOf(
            Offset(0f, 0f),
            Offset(HALF, 0f),
            Offset(HALF, HALF),
            Offset(0f, HALF)
        ).map { topLeft + it }
        val centre = topLeft + Offset(HALF / 2, HALF / 2)
        ring.indices.map { i ->
            Facet(
                listOf(ring[i], ring[(i + 1) % ring.size], centre),
                creaseTones[i],
                0f
            )
        }
    }
}

private val quarters = listOf(true, false).flatMap { isTop ->
    listOf(true, false).map { isLeft ->
        Quarter(
            isLeft,
            isTop
        )
    }
}

/** A flat square with the crease pattern every folder starts from: midlines and both diagonals. */
internal val squareFacets: List<Facet> = quarters.flatMap { it.facets }

/**
 * The sheet part-way from one figure to another. A square is folded in half twice into a packet, and
 * the figure opens out of that. Between two figures, the first closes into the packet again.
 */
fun facetsBetween(from: PaperFigure, to: PaperFigure, progress: Float): List<Facet> = when {
    progress <= 0f -> from.facets
    progress >= 1f -> to.facets
    from == Figures.Square -> folding(to, progress)
    to == Figures.Square -> folding(from, 1f - progress)
    progress < 0.5f -> opening(from, 1f - progress * 2)
    else -> opening(to, progress * 2 - 1f)
}

private fun folding(figure: PaperFigure, progress: Float) = if (progress <= PACKED) {
    packing(progress / PACKED)
} else {
    opening(figure, (progress - PACKED) / (1f - PACKED))
}

/** One half of the sheet turning over about the middle, from flat (0) to lying on the other half (1). */
private class Turn(progress: Float) {
    private val angle = progress.coerceIn(0f, 1f) * PI.toFloat()
    val along = cos(angle)
    val lift = sin(angle)
    val isOver = along < 0f

    /** How far the whole sheet slides to keep what is left of it in the middle. */
    val slide = HALF / 2 * (1f - along) / 2
}

private const val NEARNESS = 0.3f
private const val CATCHES_LIGHT = 0.5f

private fun packing(progress: Float): List<Facet> {
    val left = Turn(progress * 2)
    val top = Turn(progress * 2 - 1f)
    val standing = (progress * 2 - 1f).coerceAtLeast(0f)
    val lowerFirst = quarters.sortedBy { quarter ->
        // Turning the top half over also turns over the order of the layers in it.
        val layer = if (quarter.isLeft != (quarter.isTop && top.isOver)) 1 else 0
        if (quarter.isTop) layer + 2 else layer
    }
    return lowerFirst.flatMap { quarter -> quarter.turnedOver(left, top, standing) }
}

private fun Quarter.turnedOver(left: Turn, top: Turn, standing: Float): List<Facet> {
    val overLeft = left.takeIf { isLeft }
    val overTop = top.takeIf { isTop }
    val showsBack = (overLeft?.isOver == true) != (overTop?.isOver == true)
    val glint =
        listOfNotNull(overLeft, overTop).sumOf { (it.lift * if (it.isOver) -1f else 1f).toDouble() }
            .toFloat()
    return facets.map { facet ->
        Facet(
            corners = facet.corners.map { corner ->
                val afterLeft = if (overLeft == null) corner else corner.foldedAcross(overLeft)
                val afterTop =
                    if (overTop == null) afterLeft else afterLeft.flipped().foldedAcross(overTop)
                        .flipped()
                (afterTop - Offset(left.slide, top.slide)).turned(QUARTER_TURN * standing)
            },
            tone = (facet.tone * (1f - standing) + glint * CATCHES_LIGHT).coerceIn(-1f, 1f),
            backness = if (showsBack) 1f else 0f,
        )
    }
}

/** Swings a point left of the middle over to the right. What is lifted towards the eye looks larger. */
private fun Offset.foldedAcross(turn: Turn): Offset {
    val reach = GRID / 2 - x
    val nearness = 1f + NEARNESS * turn.lift * reach / HALF
    return Offset(GRID / 2 - reach * turn.along * nearness, GRID / 2 + (y - GRID / 2) * nearness)
}

private fun Offset.flipped() = Offset(y, x)

/**
 * The figure growing out of the packet as [progress] goes from 0 to 1. Where a corner starts depends
 * only on where it ends up, so corners that meet in the figure never come apart on the way.
 */
private fun opening(figure: PaperFigure, progress: Float): List<Facet> {
    val showing = (progress * 3).coerceAtMost(1f)
    val packet = Facet(packetCorners(1f - progress), tone = 0f, backness = 1f)
    return listOf(packet) + figure.facets.map { facet ->
        Facet(
            corners = facet.corners.map { lerp(it.onPacket(), it, progress) },
            tone = facet.tone * showing,
            backness = lerp(1f, facet.backness, showing),
        )
    }
}

private fun packetCorners(size: Float): List<Offset> {
    val reach = packetReach * size
    return listOf(
        Offset(0f, -reach),
        Offset(reach, 0f),
        Offset(0f, reach),
        Offset(-reach, 0f)
    ).map { middle + it }
}

/** The nearest place on the packet in the same direction from the middle. */
private fun Offset.onPacket(): Offset {
    val away = this - middle
    val distance = abs(away.x) + abs(away.y)
    return if (distance <= packetReach) this else middle + away * (packetReach / distance)
}

/** This point after turning the sheet by [degrees] about its middle. */
internal fun Offset.turned(degrees: Float): Offset {
    val radians = degrees * PI.toFloat() / 180f
    val (dx, dy) = this - middle
    return middle + Offset(
        dx * cos(radians) - dy * sin(radians),
        dx * sin(radians) + dy * cos(radians)
    )
}
