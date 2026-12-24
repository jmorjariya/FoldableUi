package com.example.foldableui.feature.music

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.components.detectTurning
import com.example.foldableui.ui.components.paperShadow
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.rememberTurning
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.paper.PACKED
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SheetColors
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val FULL_TURN = 2 * PI.toFloat()
private const val PLEATS_PER_TRACK = 10
private const val HUB = 0.42f
private const val HUB_FIGURE = 0.66f

/** Every other pleat ends a little short, which gives the rosette its toothed edge. */
private const val SHORT_PLEAT = 0.965f

/** Where the light comes from: above and to the left. */
private const val LIGHT = -2.2f

/**
 * The album as a pleated paper rosette. One full turn is the whole album and each eighth is a track,
 * lit as far as it has been played; what is under the pointer at the top is what you hear.
 */
@Composable
internal fun AlbumWheel(music: MusicState, modifier: Modifier = Modifier) {
    val sheet = Orime.sheet
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val turn = remember { Animatable(music.turn) }
    var isHeld by remember { mutableStateOf(false) }
    LaunchedEffect(music) {
        snapshotFlow { music.turn }.collectLatest { target ->
            if (!isHeld) turn.animateTo(nearest(turn.value, target), Motion.settle())
        }
    }
    LaunchedEffect(music) {
        snapshotFlow { music.index }.drop(1).collectLatest {
            if (isHeld) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
    }
    Box(
        modifier
            .semantics {
                contentDescription = "$ALBUM, turn to move through the album"
                stateDescription =
                    "Track ${music.index + 1} of ${music.tracks.size}, ${music.track.title}"
            }
            .pointerInput(music) {
                detectTurning(onHold = { isHeld = it }) { angle ->
                    val next = turn.value - angle / FULL_TURN
                    scope.launch { turn.snapTo(next) }
                    music.turnTo(next)
                }
            }
            .paperShadow(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val path = remember { Path() }
        Canvas(Modifier.fillMaxSize()) {
            drawRosette(path, sheet, music.tracks.size, turn.value, music.turn)
            drawCircle(sheet.ground, size.minDimension / 2 * HUB)
            drawPointer(path, sheet)
        }
        Hub(music, Modifier.fillMaxSize(HUB * HUB_FIGURE))
    }
}

/** A pinwheel that spins with the music, and folds up and opens again for each new track. */
@Composable
private fun Hub(music: MusicState, modifier: Modifier) {
    val angle = rememberTurning(music.isPlaying)
    val fold = remember { Animatable(1f) }
    LaunchedEffect(music) {
        snapshotFlow { music.index }.drop(1).collectLatest {
            fold.animateTo(PACKED, Motion.crisp())
            fold.animateTo(1f, Motion.settle())
        }
    }
    FoldedPaper(
        Figures.Pinwheel,
        modifier.graphicsLayer { rotationZ = angle() },
        progress = { fold.value.coerceIn(0f, 1f) })
}

/** The same place on the wheel as [target], counted in whichever direction is shorter from [from]. */
private fun nearest(from: Float, target: Float): Float = target + (from - target).roundToInt()

private fun DrawScope.drawRosette(
    path: Path,
    sheet: SheetColors,
    tracks: Int,
    turn: Float,
    played: Float
) {
    val radius = size.minDimension / 2
    val pleats = tracks * PLEATS_PER_TRACK
    val step = FULL_TURN / pleats
    val current = (played * tracks).toInt()
    repeat(pleats) { pleat ->
        // The part that is playing now lies at the top, under the pointer.
        val angle = (pleat - turn * pleats) * step - FULL_TURN / 4
        val isShort = pleat % 2 == 0
        val near = radius * if (isShort) SHORT_PLEAT else 1f
        val far = radius * if (isShort) 1f else SHORT_PLEAT
        path.rewind()
        path.moveTo(center + polar(radius * HUB * 0.96f, angle))
        path.lineTo(center + polar(near, angle))
        path.lineTo(center + polar(far, angle + step))
        path.lineTo(center + polar(radius * HUB * 0.96f, angle + step))
        path.close()
        val base = when {
            pleat / PLEATS_PER_TRACK != current -> if (pleat / PLEATS_PER_TRACK % 2 == 0) sheet.raised else sheet.line
            pleat < played * pleats -> sheet.front
            else -> lerp(sheet.line, sheet.front, 0.35f)
        }
        // Neighbouring pleats lean opposite ways, so the light falls on one and past the other.
        val facing = cos(angle + (if (isShort) 1 else -1) * FULL_TURN / 4 - LIGHT)
        drawPath(
            path,
            if (facing > 0) lerp(base, sheet.onGround, facing * 0.2f) else lerp(
                base,
                sheet.shadow,
                -facing * 0.24f
            )
        )
    }
}

private fun DrawScope.drawPointer(path: Path, sheet: SheetColors) {
    val half = 11.dp.toPx()
    path.rewind()
    path.moveTo(Offset(center.x - half, -half * 0.5f))
    path.lineTo(Offset(center.x + half, -half * 0.5f))
    path.lineTo(Offset(center.x, half * 1.4f))
    path.close()
    drawPath(path, sheet.onGround)
}

private fun polar(radius: Float, angle: Float) = Offset(cos(angle) * radius, sin(angle) * radius)

private fun Path.moveTo(point: Offset) = moveTo(point.x, point.y)

private fun Path.lineTo(point: Offset) = lineTo(point.x, point.y)
