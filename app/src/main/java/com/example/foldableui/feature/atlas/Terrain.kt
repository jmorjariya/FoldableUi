package com.example.foldableui.feature.atlas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import com.example.foldableui.ui.paper.Corner
import com.example.foldableui.ui.paper.add
import com.example.foldableui.ui.paper.toneOf
import com.example.foldableui.ui.paper.trianglesBetween
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.random.Random

/** Facets that are as high as each other and catch as much light, so they can be drawn in one go. */
internal class Facets(val height: Float, val tone: Float, val path: Path)

private const val COLUMNS = 30
private const val ROWS = 45
private const val SCATTER = 0.62f
private const val LOWEST = 0.08f

/** How high the relief stands, in kilometres. */
private const val RELIEF = 1.1f
private const val HEIGHT_STEPS = 5
private const val TONE_STEPS = 5

/** The hills around the city as folded paper. The plain between them stays flat and is left out. */
internal fun foldHills(): List<Facets> {
    val corners = scatteredCorners()
    val triangles =
        trianglesBetween(COLUMNS, ROWS) { column, row -> corners[row * (COLUMNS + 1) + column] }
    return triangles
        .filter { triangle -> triangle.any { it.height > 0f } }
        .groupBy { triangle ->
            heightStep(triangle) to (toneOf(
                triangle,
                RELIEF
            ) * TONE_STEPS).roundToInt()
        }
        .map { (steps, alike) ->
            val path = Path().apply { alike.forEach { add(it) } }
            Facets(steps.first / HEIGHT_STEPS.toFloat(), steps.second / TONE_STEPS.toFloat(), path)
        }
}

/** A grid whose inner corners have been nudged about, so that no two facets are alike. */
private fun scatteredCorners(): List<Corner> {
    val random = Random(seed = 5)
    val cell = Offset(mapSheet.width / COLUMNS, mapSheet.height / ROWS)
    fun nudge(index: Int, last: Int) =
        if (index == 0 || index == last) 0f else (random.nextFloat() - 0.5f) * SCATTER
    return (0..ROWS).flatMap { row ->
        (0..COLUMNS).map { column ->
            val at = mapSheet.topLeft + Offset(
                (column + nudge(column, COLUMNS)) * cell.x,
                (row + nudge(row, ROWS)) * cell.y
            )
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

private fun heightStep(triangle: List<Corner>): Int =
    (triangle.map { it.height }.average() * HEIGHT_STEPS).roundToInt()
