package com.example.foldableui.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

private const val HALF_TURN = PI.toFloat()

/**
 * Reports how far a finger moves around the [axis], in radians and clockwise. Only a movement that
 * goes around it counts: one that goes through it is left for the page, which can scroll.
 */
internal suspend fun PointerInputScope.detectTurning(
    onHold: (Boolean) -> Unit,
    axis: (IntSize) -> Offset = { Offset(it.width / 2f, it.height / 2f) },
    onTurn: (Float) -> Unit,
) =
    awaitEachGesture {
        val middle = axis(size)
        val down = awaitFirstDown(requireUnconsumed = false)
        val start = awaitTouchSlopOrCancellation(down.id) { change, moved ->
            if (moved.goesAround(change.position - middle)) change.consume()
        } ?: return@awaitEachGesture
        try {
            onHold(true)
            drag(start.id) { change ->
                onTurn(angleBetween(change.previousPosition - middle, change.position - middle))
                change.consume()
            }
        } finally {
            onHold(false)
        }
    }

private fun Offset.goesAround(arm: Offset): Boolean =
    abs(x * arm.y - y * arm.x) > abs(x * arm.x + y * arm.y)

private fun angleBetween(from: Offset, to: Offset): Float {
    val angle = atan2(to.y, to.x) - atan2(from.y, from.x)
    return when {
        angle > HALF_TURN -> angle - 2 * HALF_TURN
        angle < -HALF_TURN -> angle + 2 * HALF_TURN
        else -> angle
    }
}
