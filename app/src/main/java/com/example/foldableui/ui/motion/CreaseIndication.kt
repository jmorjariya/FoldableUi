package com.example.foldableui.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch

/**
 * How pressing feels everywhere in the app: the surface sinks a little and creases down the middle,
 * one half catching the light while the other falls into shade. Keyboard focus draws a ring.
 */
object CreaseIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        CreaseNode(interactionSource)

    override fun equals(other: Any?) = other === this
    override fun hashCode() = System.identityHashCode(this)
}

/** Everything sinks by the same distance, so a wide card does not shrink more than a small button. */
private val sinkDepth = 5.dp
private const val LEAST_SINK = 0.015f
private const val MOST_SINK = 0.08f
private const val LIGHT = 0.12f
private const val SHADE = 0.1f
private const val QUICK_TAP_DEPTH = 0.75f
private const val QUICK_TAP_MILLIS = 70

private class CreaseNode(private val source: InteractionSource) :
    Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

    private val press = Animatable(0f)
    private val layer = Paint()
    private var isFocused by mutableStateOf(false)

    override fun onAttach() {
        coroutineScope.launch {
            source.interactions.filterIsInstance<PressInteraction>().collectLatest(::react)
        }
        coroutineScope.launch {
            source.interactions.filterIsInstance<FocusInteraction>()
                .collect { isFocused = it is FocusInteraction.Focus }
        }
    }

    private suspend fun react(interaction: PressInteraction) {
        if (interaction is PressInteraction.Press) {
            press.animateTo(1f, Motion.crisp())
            return
        }
        // A quick tap can end before the crease shows, so it is always pressed most of the way first.
        if (interaction is PressInteraction.Release && press.value < QUICK_TAP_DEPTH) {
            press.animateTo(QUICK_TAP_DEPTH, tween(QUICK_TAP_MILLIS))
        }
        press.animateTo(0f, Motion.crisp())
    }

    override fun ContentDrawScope.draw() {
        val depth = press.value
        if (depth == 0f) drawContent() else drawPressed(depth)
        if (isFocused) drawFocusRing(currentValueOf(LocalContentColor))
    }

    /** Shades only the pixels the content painted, so the crease fits any shape. */
    private fun ContentDrawScope.drawPressed(depth: Float) {
        val sink = (sinkDepth.toPx() / size.maxDimension).coerceIn(LEAST_SINK, MOST_SINK)
        scale(1f - sink * depth) {
            drawContext.canvas.withSaveLayer(Rect(Offset.Zero, size), layer) {
                this@drawPressed.drawContent()
                drawCrease(depth.coerceIn(0f, 1f))
            }
        }
    }
}

private fun DrawScope.drawCrease(depth: Float) {
    val half = Size(size.width / 2, size.height)
    drawRect(Color.White, size = half, alpha = LIGHT * depth, blendMode = BlendMode.SrcAtop)
    val middle = Offset(half.width, 0f)
    drawRect(
        Color.Black,
        topLeft = middle,
        size = half,
        alpha = SHADE * depth,
        blendMode = BlendMode.SrcAtop
    )
}

private fun DrawScope.drawFocusRing(color: Color) {
    val stroke = 2.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke, stroke),
        size = Size(size.width - 2 * stroke, size.height - 2 * stroke),
        cornerRadius = CornerRadius(14.dp.toPx()),
        style = Stroke(stroke),
    )
}
