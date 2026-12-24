package com.example.foldableui.feature.move

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.foldableui.day.clock
import com.example.foldableui.ui.components.slideAlong
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.FigureShadow
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.Sheet
import com.example.foldableui.ui.theme.colors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TROT_MILLIS = 900
private const val HOPS = 26f
private val HopHeight = 9.dp
private val FoxSize = 44.dp

/** Within this share of the trail from where it is going, the fox slows down to a walk. */
private const val SLOWING = 0.05f

/** How far the fox leans into a slope, compared to the slope itself. */
private const val LEAN = 0.35f
private const val DEGREES = 180f / PI.toFloat()

/** This morning's climb as a paper mountain. The fox follows a finger along the ridge. */
@Composable
internal fun ClimbPicture(move: MoveState, modifier: Modifier = Modifier) {
    val sheet = Orime.sheet
    val haptics = LocalHapticFeedback.current
    val entrance = LocalEntrance.current
    var isHeld by remember { mutableStateOf(false) }
    val pace =
        if (isHeld) Motion.crisp<Float>() else tween(TROT_MILLIS, easing = FastOutSlowInEasing)
    val share = animateFloatAsState(move.share, pace, label = "share")
    val along = { share.value * Motion.Unfold.transform(entrance()) }
    val place = climb.at(move.share)
    val where = "${move.stop.name}, ${place.time.clock()}, ${place.height.roundToInt()} metres up"
    BoxWithConstraints(
        modifier.slideAlong(move.share, "Climb", where, onHold = { isHeld = it }) { target ->
            val stop = move.stop
            move.share = target
            if (move.stop != stop) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        },
    ) {
        val scene =
            rememberScene(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()))
        val path = remember { Path() }
        Canvas(Modifier.fillMaxSize()) {
            drawScene(
                scene,
                path,
                along(),
                Motion.Unfold.transform(entrance()),
                sheet
            )
        }
        ClimbingFox(
            Modifier
                .size(FoxSize)
                .graphicsLayer {
                    val now = along()
                    val foot = scene.ridge(now)
                    val hop =
                        (abs(move.share - now) / SLOWING).coerceAtMost(1f) * abs(sin(now * HOPS * PI.toFloat())) * HopHeight.toPx()
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    translationX =
                        (foot.x - size.width / 2).coerceAtMost(scene.size.width - size.width)
                            .coerceAtLeast(0f)
                    translationY = foot.y - size.height - hop
                    rotationZ = scene.slope(now) * DEGREES * LEAN
                },
        )
    }
}

/** In a colour of its own, and with a shadow, so that its white chin shows against the pale sky. */
@Composable
private fun ClimbingFox(modifier: Modifier) {
    val colors = Sheet.Persimmon.colors(Orime.sheet.isDark)
    Box(modifier) {
        FigureShadow(Figures.Fox, Modifier.matchParentSize(), colors.deep, height = 3.dp)
        FoldedPaper(Figures.Fox, Modifier.matchParentSize(), colors)
    }
}

@Composable
private fun rememberScene(size: Size): Scene {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val style: TextStyle = Orime.type.small
    return remember(size, density, style) { Scene(size, density) { measurer.measure(it, style) } }
}

private fun Scene.slope(share: Float): Float {
    val step = 0.012f
    val rise: Offset = ridge(share + step) - ridge(share - step)
    return atan2(rise.y, rise.x)
}
