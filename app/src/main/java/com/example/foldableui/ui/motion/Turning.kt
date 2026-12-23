package com.example.foldableui.ui.motion

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember

private const val DEGREES_PER_SECOND = 70f
private const val FULL_TURN = 360f
private const val NANOS = 1_000_000_000f

/** Seconds a wheel takes to get up to speed or to run down. */
private const val INERTIA = 0.9f

/**
 * The angle of something that turns while [isTurning], in degrees. It gathers speed and runs down
 * gently, and never jumps back when it is stopped and started again.
 */
@Composable
fun rememberTurning(isTurning: Boolean): () -> Float {
    val angle = remember { mutableFloatStateOf(0f) }
    val speed = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isTurning) {
        var last = withInfiniteAnimationFrameNanos { it }
        while (isTurning || speed.floatValue > 0f) {
            withInfiniteAnimationFrameNanos { now ->
                val seconds = (now - last) / NANOS
                last = now
                val step = DEGREES_PER_SECOND / INERTIA * seconds * if (isTurning) 1f else -1f
                speed.floatValue = (speed.floatValue + step).coerceIn(0f, DEGREES_PER_SECOND)
                angle.floatValue = (angle.floatValue + speed.floatValue * seconds) % FULL_TURN
            }
        }
    }
    return { angle.floatValue }
}
