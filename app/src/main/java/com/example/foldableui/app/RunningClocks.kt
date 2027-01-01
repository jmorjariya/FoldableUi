package com.example.foldableui.app

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay

private const val TICK_MILLIS = 250L
private const val NANOS_IN_SECOND = 1_000_000_000f
private const val NANOS_IN_MILLISECOND = 1_000_000L

/**
 * Lets time pass for the music, the kitchen timer and a walk. They belong to the app and not to a
 * screen, so they go on while another one is open. The music makes no sound: only its time is real.
 */
@Composable
internal fun RunningClocks(model: OrimeViewModel) {
    Clock(model.music.isPlaying, model.musicClock)
    Clock(model.kitchen.isRunning, model.kitchenClock)
    Clock(model.move.isRunning, model.walkClock)
}

/**
 * Passes on the time that really went by, which is more than a tick whenever the app was in the background or
 * the device asleep. It remembers when it last did, and so has to outlive the activity, or be saved along with
 * what it drives.
 */
internal class RunningClock(private val onTick: (seconds: Float) -> Unit) {
    private var last: Long? = null

    fun tick(now: Long) {
        last?.let { onTick((now - it) / NANOS_IN_SECOND) }
        last = now
    }

    fun stop() {
        last = null
    }

    companion object {
        fun saver(onTick: (seconds: Float) -> Unit): Saver<RunningClock, Long> = Saver(
            save = { it.last },
            restore = { last -> RunningClock(onTick).apply { this.last = last } },
        )
    }
}

@Composable
private fun Clock(isRunning: Boolean, clock: RunningClock) = LaunchedEffect(isRunning, clock) {
    if (!isRunning) return@LaunchedEffect clock.stop()
    while (true) {
        clock.tick(now())
        delay(TICK_MILLIS)
    }
}

/** The clock behind the frames stands still while the device sleeps, so the time it has slept is added. */
private suspend fun now(): Long {
    val asleep = SystemClock.elapsedRealtime() - SystemClock.uptimeMillis()
    return withFrameNanos { it } + asleep * NANOS_IN_MILLISECOND
}
