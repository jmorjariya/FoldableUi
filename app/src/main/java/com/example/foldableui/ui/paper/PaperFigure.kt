package com.example.foldableui.ui.paper

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import kotlin.math.cos
import kotlin.math.sin

/** Figures are drawn on a square this many units wide. */
const val GRID = 100f

private const val LEAN = 0.8f

/**
 * One flat plane of folded paper. [tone] is how much light it catches from -1 to 1, and [backness]
 * which side of the paper shows: 0 for the front, 1 for the back.
 */
@Immutable
data class Facet(val corners: List<Offset>, val tone: Float, val backness: Float) {

    private val lean =
        (corners.sumOf { it.x.toDouble() }.toFloat() / corners.size / GRID - 0.5f) * 2f * LEAN

    /** Tone once the light has swung round by [light] radians. */
    fun litBy(light: Float): Float = (tone * cos(light) + lean * sin(light)).coerceIn(-1f, 1f)
}

/** An origami figure. Later [facets] lie on top of earlier ones. */
@Immutable
data class PaperFigure(val facets: List<Facet>)
