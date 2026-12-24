package com.example.foldableui.feature.move

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import com.example.foldableui.ui.paper.Corner
import com.example.foldableui.ui.paper.add
import com.example.foldableui.ui.paper.toneOf
import com.example.foldableui.ui.paper.trianglesBetween
import kotlin.math.roundToInt
import kotlin.random.Random

private const val ROWS = 4
private const val TONE_STEPS = 6
private const val NUDGE_ALONG = 0.012f
private const val NUDGE_DOWN = 0.09f

/** How far each row of the mountain comes forward, and how deep it is folded in between. */
private const val STEP_FORWARD = 0.05f
private const val ROUGHNESS = 0.16f

/** The facets that catch the same light, as one path. */
internal class Slopes(val tone: Float, val path: Path)

/**
 * The climb as a paper mountain that fills [size], with [top] metres at its upper edge and the sea at
 * the lower one. Its ridge follows the readings exactly. Only the folds below that are made up.
 */
internal fun foldMountain(climb: Climb, top: Float, size: Size): List<Slopes> {
    val columns = climb.readings.lastIndex
    val corners = scatteredCorners(climb, top)
    return trianglesBetween(columns, ROWS) { column, row -> corners[row * (columns + 1) + column] }
        .groupBy { triangle -> (toneOf(triangle, relief = 1f) * TONE_STEPS).roundToInt() }
        .map { (step, alike) ->
            val path = Path().apply {
                alike.forEach {
                    add(it) { at ->
                        Offset(
                            at.x * size.width,
                            at.y * size.height
                        )
                    }
                }
            }
            Slopes(step / TONE_STEPS.toFloat(), path)
        }
}

/** Rows of corners from the ridge down to the sea, in shares of the picture. */
private fun scatteredCorners(climb: Climb, top: Float): List<Corner> {
    val random = Random(seed = 11)
    fun nudge(reach: Float) = (random.nextFloat() - 0.5f) * 2 * reach
    return (0..ROWS).flatMap { row ->
        climb.readings.mapIndexed { index, reading ->
            val isInside = row in 1 until ROWS
            val isEnd = index == 0 || index == climb.readings.lastIndex
            val along =
                reading.kilometres / climb.length + if (isInside && !isEnd) nudge(NUDGE_ALONG) else 0f
            val down = row / ROWS.toFloat() + if (isInside) nudge(NUDGE_DOWN) else 0f
            Corner(
                Offset(along, 1f - reading.height / top * (1f - down)),
                row * STEP_FORWARD + random.nextFloat() * ROUGHNESS
            )
        }
    }
}
