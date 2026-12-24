package com.example.foldableui.feature.kirigami

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * One layer of the folded sheet: a slice of a circle, [angle] radians wide, that stands on its tip.
 * A point on it is given as a share of the width (x, from the left fold to the right one) and of the
 * radius (y, from the tip outwards), so a cut stays where it is however the paper is folded.
 */
@Immutable
internal data class Wedge(val angle: Float) {

    /** Where a point is on a sheet with a radius of 1, seen from its tip. */
    fun place(point: Offset): Offset {
        val direction = (point.x - 0.5f) * angle
        return Offset(sin(direction), -cos(direction)) * point.y
    }

    fun pointAt(place: Offset): Offset =
        Offset(atan2(place.x, -place.y) / angle + 0.5f, place.getDistance())
}

internal fun wedgeOf(layers: Int) = Wedge(2 * PI.toFloat() / layers)

/**
 * The sheet on its way from a folded packet ([open] is 0) to a full circle (1). Every second layer
 * keeps its shape and turns, like the blades of a hand fan, and the ones between them fold over.
 */
internal class Fan(private val wedge: Wedge, val layers: Int, private val open: Float) {

    /** The direction of a fold, in radians from upright. In the packet they lie on the left and on the right in turn. */
    private fun fold(index: Int): Float {
        val packed = if (index % 2 == 0) -wedge.angle / 2 else wedge.angle / 2
        return lerp(packed, (index - layers / 2f) * wedge.angle, open)
    }

    /** Which way the middle of a layer points. */
    fun direction(layer: Int): Float = (fold(layer) + fold(layer + 1)) / 2

    /** How wide a layer looks compared to lying flat. Below zero it shows its other side. */
    fun width(layer: Int): Float =
        if (layer % 2 == 0) 1f else (fold(layer + 1) - fold(layer)) / wedge.angle

    /** How far the sheet reaches down below its middle, as a share of its radius. */
    val depth: Float get() = (-cos(fold(0))).coerceAtLeast(0f)

    fun place(layer: Int, point: Offset): Offset = matrix(layer).map(wedge.place(point))

    /** Takes the wedge to where [layer] lies. Neighbours are mirror images, so they always share a fold. */
    fun matrix(layer: Int): Matrix {
        val isMirrored = layer % 2 == 1
        val left = fold(if (isMirrored) layer + 1 else layer)
        val right = fold(if (isMirrored) layer else layer + 1)
        val across = 2 * sin(wedge.angle / 2)
        val along = 2 * cos(wedge.angle / 2)
        return Matrix().apply {
            values[Matrix.ScaleX] = (sin(right) - sin(left)) / across
            values[Matrix.SkewY] = (cos(left) - cos(right)) / across
            values[Matrix.SkewX] = -(sin(left) + sin(right)) / along
            values[Matrix.ScaleY] = (cos(left) + cos(right)) / along
        }
    }
}
