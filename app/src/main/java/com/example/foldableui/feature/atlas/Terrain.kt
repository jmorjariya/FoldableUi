package com.example.foldableui.feature.atlas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

/** Facets that are as high as each other and catch as much light, so they can be drawn in one go. */
internal class Facets(val height: Float, val tone: Float, val path: Path)

private const val COLUMNS = 30
private const val ROWS = 45
private const val SCATTER = 0.62f
private const val LOWEST = 0.08f

/** How high the relief stands, in kilometres, and from where the light falls on it: over the left shoulder. */
private const val RELIEF = 1.1f
private const val LIGHT_X = -0.52f
private const val LIGHT_Y = -0.58f
private const val LIGHT_Z = 0.63f
private const val HEIGHT_STEPS = 5
private const val TONE_STEPS = 5

private class Corner(val at: Offset, val height: Float)

/** The hills around the city as folded paper. The plain between them stays flat and is left out. */
internal fun foldHills(): List<Facets> {
    val corners = scatteredCorners()
    fun corner(column: Int, row: Int) = corners[row * (COLUMNS + 1) + column]
    val triangles = (0 until ROWS * COLUMNS).flatMap { cell ->
        val (row, column) = cell / COLUMNS to cell % COLUMNS
        val (a, b) = corner(column, row) to corner(column + 1, row)
        val (c, d) = corner(column, row + 1) to corner(column + 1, row + 1)
        if ((row + column) % 2 == 0) listOf(listOf(a, b, c), listOf(b, d, c)) else listOf(listOf(a, b, d), listOf(a, d, c))
    }
    return triangles
        .filter { triangle -> triangle.any { it.height > 0f } }
        .groupBy { triangle -> heightStep(triangle) to toneStep(triangle) }
        .map { (steps, alike) ->
            val path = Path().apply { alike.forEach { add(it) } }
            Facets(steps.first / HEIGHT_STEPS.toFloat(), steps.second / TONE_STEPS.toFloat(), path)
        }
}

/** A grid whose inner corners have been nudged about, so that no two facets are alike. */
private fun scatteredCorners(): List<Corner> {
    val random = Random(seed = 5)
    val cell = Offset(mapSheet.width / COLUMNS, mapSheet.height / ROWS)
    fun nudge(index: Int, last: Int) = if (index == 0 || index == last) 0f else (random.nextFloat() - 0.5f) * SCATTER
    return (0..ROWS).flatMap { row ->
        (0..COLUMNS).map { column ->
            val at = mapSheet.topLeft + Offset((column + nudge(column, COLUMNS)) * cell.x, (row + nudge(row, ROWS)) * cell.y)
            Corner(at, heightAt(at))
        }
    }
}

private fun heightAt(place: Offset): Float {
    val height = hills.map { hill ->
        val away = (place - hill.top).getDistance() / hill.spread
        hill.height * exp(-away * away / 2)
    }.sum()
    return if (height < LOWEST) 0f else height.coerceAtMost(1f)
}

private fun heightStep(triangle: List<Corner>): Int = (triangle.map { it.height }.average() * HEIGHT_STEPS).roundToInt()

/** How much more light than the plain a facet gets, or how much less. */
private fun toneStep(triangle: List<Corner>): Int {
    val (a, b, c) = triangle
    val (ux, uy) = b.at - a.at
    val (vx, vy) = c.at - a.at
    val uz = (b.height - a.height) * RELIEF
    val vz = (c.height - a.height) * RELIEF
    val x = uy * vz - uz * vy
    val y = uz * vx - ux * vz
    val z = ux * vy - uy * vx
    val light = (x * LIGHT_X + y * LIGHT_Y + z * LIGHT_Z) / sqrt(hypot(x, y) * hypot(x, y) + z * z)
    return ((light - LIGHT_Z) * 2f).coerceIn(-1f, 1f).times(TONE_STEPS).roundToInt()
}

private fun Path.add(triangle: List<Corner>) {
    triangle.forEachIndexed { index, corner -> if (index == 0) moveTo(corner.at.x, corner.at.y) else lineTo(corner.at.x, corner.at.y) }
    close()
}
