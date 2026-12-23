package com.example.foldableui.feature.music

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay

private const val TICK_MILLIS = 250L

/**
 * Stands in for a player. The app makes no sound, but whatever follows the music needs time to pass,
 * on every screen and not just on the one that shows it.
 */
@Composable
fun Playback(music: MusicState) {
    LaunchedEffect(music, music.isPlaying) {
        while (music.isPlaying) {
            delay(TICK_MILLIS)
            music.advance(TICK_MILLIS / 1000f)
        }
    }
}
