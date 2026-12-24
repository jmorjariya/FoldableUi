package com.example.foldableui.feature.mail

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.components.ActionPhase
import com.example.foldableui.ui.components.PendingAction
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.FoldedPaper

private const val FLIGHT_MILLIS = 1050
private val PlaneSize = 128.dp

/** How far above the reply box the plane is folded, as a share of its own size. */
private const val HOVER = 0.75f
private const val DIP = 0.35f

/**
 * While a reply is being sent, the letter it is written on folds itself into a plane above the reply
 * box, then flies off through the top corner. It lies over the page and moves nothing on it.
 */
@Composable
internal fun PlaneFlight(phase: ActionPhase, from: () -> Offset) {
    val fold = remember { Animatable(0f) }
    val flight = remember { Animatable(0f) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var window by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(phase) {
        when (phase) {
            ActionPhase.Working -> {
                flight.snapTo(0f)
                fold.snapTo(0f)
                fold.animateTo(
                    1f,
                    tween(PendingAction.WORK_MILLIS.toInt(), easing = FastOutSlowInEasing)
                )
            }

            ActionPhase.Done -> flight.animateTo(1f, tween(FLIGHT_MILLIS, easing = Motion.TakeOff))
            ActionPhase.Idle -> flight.snapTo(1f)
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .clearAndSetSemantics {}
            .onGloballyPositioned {
                origin = it.positionInRoot()
                window = it.size
            },
    ) {
        if (phase == ActionPhase.Idle) return@Box
        FoldedPaper(
            figure = Figures.Plane,
            modifier = Modifier
                .size(PlaneSize)
                .graphicsLayer {
                    val start =
                        from() - origin - Offset(size.width / 2, size.height * (0.5f + HOVER))
                    val exit = Offset(window.width + size.width, -size.height * 1.5f)
                    val t = flight.value
                    val low = lerp(start, exit, 0.35f) + Offset(0f, size.height * DIP)
                    val place = lerp(lerp(start, low, t), lerp(low, exit, t), t)
                    translationX = place.x
                    translationY = place.y
                    rotationZ = 14f * (1f - t) * t * 4f
                    alpha = (fold.value * 5f).coerceAtMost(1f)
                },
            progress = { fold.value },
        )
    }
}
