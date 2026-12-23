package com.example.foldableui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay

private const val TICK_MILLIS = 250L
private const val NANOS_IN_SECOND = 1_000_000_000f

/**
 * Lets time pass for the music, the kitchen timer and a walk. They belong to the app and not to a
 * screen, so they go on while another one is open. The music makes no sound: only its time is real.
 */
@Composable
internal fun RunningClocks(model: OrimeViewModel) {
    Clock(model.music.isPlaying, model.music::advance)
    Clock(model.kitchen.isRunning, model.kitchen::advance)
    Clock(model.move.isRunning, model.move::advance)
}

/** Passes on the time that really went by, which is more than a tick whenever the app was in the background. */
@Composable
private fun Clock(isRunning: Boolean, onTick: (seconds: Float) -> Unit) {
    val tick by rememberUpdatedState(onTick)
    LaunchedEffect(isRunning) {
        if (!isRunning) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            delay(TICK_MILLIS)
            val now = withFrameNanos { it }
            tick((now - last) / NANOS_IN_SECOND)
            last = now
        }
    }
}
