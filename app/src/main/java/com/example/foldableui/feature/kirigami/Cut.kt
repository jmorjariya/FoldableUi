package com.example.foldableui.feature.kirigami

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Compared to a sheet with a radius of 1. */
private const val HOLE_RADIUS = 0.045f
private const val SMALLEST_AREA = 0.0008f
private const val HOLE_CORNERS = 24
private const val SLIT_WIDTH = 0.04f
private const val SHORTEST_SLIT = 0.05f

/** A slit is never wider than this, compared to its length. */
private const val SLIT_SHARE = 0.3f
private const val SLIT_CORNERS = 12
private const val PROBES_ACROSS = 32
private const val PROBES_ALONG = 48

/** A closed line on the [Wedge]. What lies inside is missing from every layer. */
@Immutable
internal data class Cut(val outline: List<Offset>) {

    /** False if it only goes through air, or through what the [others] have already taken away. */
    fun removesPaper(others: List<Cut>, wedge: Wedge): Boolean {
        val line = outline.map(wedge::place)
        val holes = others.map { it.outline.map(wedge::place) }
        return probes.any { probe ->
            val point = wedge.place(probe)
            line.surrounds(point) && holes.none { it.surrounds(point) }
        }
    }
}

/** Counts how often the closed line through these corners goes around [point]. */
private fun List<Offset>.surrounds(point: Offset): Boolean = indices.sumOf<Int> { index ->
    val from = this[index]
    val to = this[(index + 1) % size]
    val crossing = from.x + (point.y - from.y) / (to.y - from.y) * (to.x - from.x)
    when {
        from.y <= point.y == to.y <= point.y || crossing <= point.x -> 0
        to.y > from.y -> 1
        else -> -1
    }
} != 0

/** Points spread over a layer, close enough together for even the smallest hole to meet some of them. */
private val probes: List<Offset> = (1 until PROBES_ACROSS).flatMap { column ->
    (1 until PROBES_ALONG).map { row ->
        Offset(
            column / PROBES_ACROSS.toFloat(),
            row / PROBES_ALONG.toFloat()
        )
    }
}

/** What a stroke of the scissors goes around, or a slit if that is next to nothing. Null if they have hardly moved. */
internal fun cutAlong(stroke: List<Offset>, wedge: Wedge): Cut? {
    val corners = stroke.map(wedge::place)
    val area =
        corners.zip(corners.drop(1) + corners.first()) { a, b -> a.x * b.y - b.x * a.y }.sum() / 2
    if (abs(area) >= SMALLEST_AREA) return Cut(stroke)
    val start = corners.first()
    val end = corners.maxBy { (it - start).getDistance() }
    return if ((end - start).getDistance() < SHORTEST_SLIT) null else slit(start, end, wedge)
}

/** Widest in the middle and pointed at both ends, like the mark of a knife. */
private fun slit(from: Offset, to: Offset, wedge: Wedge): Cut {
    val along = to - from
    val length = along.getDistance()
    val aside = Offset(-along.y, along.x) / length * (min(SLIT_WIDTH, length * SLIT_SHARE) / 2)
    val steps = List(SLIT_CORNERS) { it / SLIT_CORNERS.toFloat() }
    val there = steps.map { from + along * it + aside * sin(PI.toFloat() * it) }
    val back = steps.map { to - along * it - aside * sin(PI.toFloat() * it) }
    return Cut((there + back).map(wedge::pointAt))
}

/** A round hole. */
internal fun punch(middle: Offset, wedge: Wedge): Cut = Cut(
    List(HOLE_CORNERS) { corner ->
        val direction = 2 * PI.toFloat() * corner / HOLE_CORNERS
        wedge.pointAt(wedge.place(middle) + Offset(cos(direction), sin(direction)) * HOLE_RADIUS)
    },
)

/** How a sheet has been folded and cut. */
@Immutable
internal data class Design(val name: String, val layers: Int, val cuts: List<Cut>) {

    val summary: String
        get() = "$layers layers, " + when (cuts.size) {
            0 -> "not cut yet"
            1 -> "1 cut"
            else -> "${cuts.size} cuts"
        }

    /** True if more has changed than one cut, so that the paper has to be folded up and opened again. */
    fun isAnotherSheetThan(other: Design): Boolean {
        val changed = (cuts - other.cuts.toSet()).size + (other.cuts - cuts.toSet()).size
        return layers != other.layers || changed > 1
    }
}
