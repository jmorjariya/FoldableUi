package com.example.foldableui.ui.paper

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import kotlin.math.hypot
import kotlin.math.sqrt

/** From where light falls on paper in relief: over the left shoulder. */
private const val LIGHT_X = -0.52f
private const val LIGHT_Y = -0.58f
private const val LIGHT_Z = 0.63f

/** A corner of a facet: where it is in the picture, and how far it stands out of it. */
internal class Corner(val at: Offset, val height: Float)

/** How much more light than a flat sheet this triangle catches, up to 1, or how much less, down to -1. */
internal fun toneOf(triangle: List<Corner>, relief: Float): Float {
    val (a, b, c) = triangle
    val (ux, uy) = b.at - a.at
    val (vx, vy) = c.at - a.at
    val uz = (b.height - a.height) * relief
    val vz = (c.height - a.height) * relief
    val x = uy * vz - uz * vy
    val y = uz * vx - ux * vz
    val z = ux * vy - uy * vx
    val light = (x * LIGHT_X + y * LIGHT_Y + z * LIGHT_Z) / sqrt(hypot(x, y) * hypot(x, y) + z * z)
    return ((light - LIGHT_Z) * 2f).coerceIn(-1f, 1f)
}

/** The two halves of each cell in a grid of corners, split along alternate diagonals. */
internal fun trianglesBetween(
    columns: Int,
    rows: Int,
    corner: (column: Int, row: Int) -> Corner
): List<List<Corner>> =
    (0 until rows * columns).flatMap { cell ->
        val (row, column) = cell / columns to cell % columns
        val (a, b) = corner(column, row) to corner(column + 1, row)
        val (c, d) = corner(column, row + 1) to corner(column + 1, row + 1)
        if ((row + column) % 2 == 0) listOf(listOf(a, b, c), listOf(b, d, c)) else listOf(
            listOf(
                a,
                b,
                d
            ), listOf(a, d, c)
        )
    }

internal fun Path.add(triangle: List<Corner>, place: (Offset) -> Offset = { it }) {
    triangle.map { place(it.at) }
        .forEachIndexed { index, at -> if (index == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y) }
    close()
}
