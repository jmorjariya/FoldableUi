package com.example.foldableui.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer

private const val TURN_MILLIS = 460
private const val EDGE_ON = 90f
private const val LIFTED_SHADE = 0.35f
private const val CAMERA_DISTANCE = 40f

/**
 * Leaves hung from their top edge, like a calendar on the wall. A later one is uncovered as the one
 * before it is turned up and out of the way; an earlier one falls back down over what came after it.
 * All leaves have to be the same size, so that nothing below the pad moves. [shade] is their dark ink.
 */
@Composable
fun <T> LeafPad(
    leaf: T,
    order: (T) -> Long,
    shade: Color,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    val pad = updateTransition(leaf, label = "pad")
    pad.AnimatedContent(modifier, transitionSpec = { stacked(order) }) { shown ->
        val lift = transition.animateFloat(
            { tween(TURN_MILLIS, easing = FastOutSlowInEasing) },
            label = "lift"
        ) { state ->
            val other =
                if (state == EnterExitState.PreEnter) pad.segment.initialState else pad.targetState
            if (state != EnterExitState.Visible && order(shown) < order(other)) 1f else 0f
        }
        Box(Modifier.turnUp(shade) { lift.value }) { content(shown) }
    }
}

/** Later leaves always lie under earlier ones, however quickly somebody leafs through them. */
private fun <T> AnimatedContentTransitionScope<T>.stacked(order: (T) -> Long) = ContentTransform(
    targetContentEnter = EnterTransition.None,
    initialContentExit = ExitTransition.KeepUntilTransitionsFinished,
    targetContentZIndex = -order(targetState).toFloat(),
    sizeTransform = null,
)

/** Swings content up around its top edge until it is edge-on, while it falls into shade. */
private fun Modifier.turnUp(shade: Color, lift: () -> Float): Modifier = graphicsLayer {
    val lifted = lift()
    transformOrigin = TransformOrigin(0.5f, 0f)
    cameraDistance = CAMERA_DISTANCE
    rotationX = EDGE_ON * lifted
    // The shade must only fall on the paper itself, which needs a layer of its own while it turns.
    compositingStrategy =
        if (lifted > 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
}.drawWithContent {
    drawContent()
    val lifted = lift()
    if (lifted > 0f) drawRect(shade, alpha = LIFTED_SHADE * lifted, blendMode = BlendMode.SrcAtop)
}
