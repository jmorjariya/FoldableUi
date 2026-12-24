package com.example.foldableui.feature.welcome

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.fold.FoldEnvironment
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.fold.glide
import com.example.foldableui.ui.fold.openForHinge
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.entranceProgress
import com.example.foldableui.ui.paper.FigureShadow
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.theme.Orime
import kotlinx.coroutines.launch
import kotlin.math.PI

/** Dragging this far, in any direction, folds the whole crane. */
private val FullFold = 210.dp
private const val STEPS = 8
private const val FLAT = 180f

/** How far the light has turned once the device stands at a right angle. */
private const val LIGHT_SWING = PI.toFloat() / 4

/** The sheet itself, centred on the crease. Any drag folds it, and dragging back opens it again. */
@Composable
internal fun FoldingSheet(state: WelcomeState, hingeAngle: Float?) {
    val fold = LocalFold.current
    val (centre, side) = fold.sheetPlace()
    val nudge by rememberNudge()
    val hover by rememberHover()
    val entrance = LocalEntrance.current
    val scope = rememberCoroutineScope()
    StepTicks(state)
    LookaheadScope {
        Box(
            Modifier
                .offset(centre.x - side / 2, centre.y - side / 2)
                .glide(this)
                .size(side)
                .pointerInput(state) {
                    detectFold(
                        state::grab,
                        onDrag = { scope.launch { state.drag(it) } },
                        onEnd = { scope.launch { state.letGo() } })
                }
                .semantics {
                    contentDescription =
                        if (state.isFolded) "Paper crane" else "Flat sheet of paper"
                }
                .graphicsLayer {
                    val arrived = entranceProgress(entrance(), 0)
                    alpha = arrived
                    scaleX = 0.86f + 0.14f * arrived
                    scaleY = scaleX
                    if (state.isFolded) translationY = hover * HoverHeight.toPx() * state.progress
                },
        ) {
            Paper(
                progress = { if (state.progress > 0f) state.progress else nudge },
                light = lightFrom(hingeAngle)
            )
        }
    }
}

/** Bending the device swings the light across the paper, as it would with a real sheet in your hands. */
private fun lightFrom(hingeAngle: Float?): Float =
    (1f - openForHinge(hingeAngle ?: FLAT)) * LIGHT_SWING

@Composable
private fun Paper(progress: () -> Float, light: Float) {
    FigureShadow(Figures.Crane, Modifier.fillMaxSize(), progress = progress)
    FoldedPaper(
        Figures.Crane,
        Modifier.fillMaxSize(),
        Orime.sheet.turnedOver(),
        light = { light },
        progress = progress
    )
}

/** Centre and size of the sheet: across the hinge when open, on the upper page otherwise. */
private fun FoldEnvironment.sheetPlace(): Pair<DpOffset, Dp> = when (val spread = spread) {
    is Spread.Facing ->
        DpOffset(
            spread.first + spread.gutter / 2,
            window.height * 0.4f
        ) to minOf(window.width * 0.6f, window.height * 0.56f)

    is Spread.Stacked ->
        DpOffset(window.width / 2, (spread.first + insets.top) / 2) to minOf(
            window.width,
            spread.first - insets.top
        ) * 0.76f

    Spread.Single ->
        DpOffset(window.width / 2, window.height * 0.33f) to minOf(
            window.width * 0.76f,
            window.height * 0.44f
        )
}

/** A click under the finger at every step of the fold, like a crease being pressed flat. */
@Composable
private fun StepTicks(state: WelcomeState) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state) {
        var last = (state.progress * STEPS).toInt()
        snapshotFlow { (state.progress * STEPS).toInt() }.collect { step ->
            if (step != last) {
                haptics.performHapticFeedback(if (step == STEPS) HapticFeedbackType.Confirm else HapticFeedbackType.SegmentTick)
            }
            last = step
        }
    }
}

private suspend fun PointerInputScope.detectFold(
    onStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onEnd: () -> Unit
) {
    var from = Offset.Zero
    detectDragGestures(
        onDragStart = { from = it; onStart() },
        onDragEnd = onEnd,
        onDragCancel = onEnd,
    ) { change, _ ->
        change.consume()
        onDrag((change.position - from).getDistance() / FullFold.toPx())
    }
}

private val HoverHeight = 7.dp
private const val HOVER_MILLIS = 2600
private const val NUDGE_MILLIS = 3200
private const val NUDGE = 0.085f

/** A corner lifts now and then to show that the sheet can be folded. */
@Composable
private fun rememberNudge(): State<Float> =
    rememberInfiniteTransition(label = "nudge").animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = NUDGE_MILLIS
                0f at NUDGE_MILLIS / 2
                NUDGE at NUDGE_MILLIS * 2 / 3
                0f at NUDGE_MILLIS * 5 / 6
            },
        ),
        label = "nudge",
    )

/** The finished crane rides gently up and down. */
@Composable
private fun rememberHover(): State<Float> =
    rememberInfiniteTransition(label = "hover").animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(HOVER_MILLIS, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "hover",
    )
