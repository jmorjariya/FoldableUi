package com.example.foldableui.feature.music

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.foldableui.day.asClock
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime

/** The eight tracks in the order they are on the album. */
@Composable
internal fun TrackList(music: MusicState, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        music.tracks.forEachIndexed { index, track ->
            TrackRow(
                index + 1,
                track,
                isCurrent = index == music.index,
                isPlaying = music.isPlaying
            ) { music.play(index) }
        }
    }
}

@Composable
private fun TrackRow(
    number: Int,
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit
) {
    val sheet = Orime.sheet
    val paper by animateColorAsState(
        if (isCurrent) sheet.raised else sheet.raised.copy(alpha = 0f),
        Motion.settle(),
        label = "row"
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Play", role = Role.Button, onClick = onPlay)
            .semantics { selected = isCurrent }
            .clip(ControlShape)
            .background(paper)
            .heightIn(min = 54.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(34.dp)) {
            if (isCurrent) Levels(isPlaying) else Text(
                "$number",
                color = sheet.onGroundSoft,
                style = Orime.type.label
            )
        }
        Text(track.title, Modifier.weight(1f), style = Orime.type.heading)
        Text(track.seconds.asClock(), color = sheet.onGroundSoft, style = Orime.type.label)
    }
}

private const val LOWEST = 0.3f
private val beats = listOf(420, 610, 500)

/** Three pleats that dance while the track plays and lie low when it does not. Nothing runs while they lie. */
@Composable
private fun Levels(isPlaying: Boolean) {
    val color = Orime.sheet.mark
    val rise by animateFloatAsState(if (isPlaying) 1f else 0f, Motion.settle(), label = "rise")
    val levels = if (isPlaying || rise > 0f) dance() else beats.map { { LOWEST } }
    Canvas(Modifier.size(18.dp)) {
        val width = size.width / (beats.size * 1.6f)
        levels.forEachIndexed { index, level ->
            val height = size.height * lerp(LOWEST, level(), rise.coerceIn(0f, 1f))
            drawRect(color, Offset(index * width * 1.6f, size.height - height), Size(width, height))
        }
    }
}

@Composable
private fun dance(): List<() -> Float> {
    val dance = rememberInfiniteTransition(label = "levels")
    return beats.map { millis ->
        val beat = infiniteRepeatable(
            tween<Float>(millis, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        )
        val level = dance.animateFloat(LOWEST, 1f, beat, label = "level");
        { level.value }
    }
}
