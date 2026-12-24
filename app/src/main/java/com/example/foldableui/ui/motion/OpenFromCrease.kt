package com.example.foldableui.ui.motion

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Where a surface folds: a line [position] of the way across it, or down it when not [isVertical]. */
@Immutable
data class Crease(val position: Float, val isVertical: Boolean)

private const val EDGE_ON = 90f
private const val CAMERA = 22f
private const val VALLEY_SHADE = 0.55f
private const val LIT_SHADE = 0.06f
private const val FAR_SHADE = 0.24f
private const val COVERED_SHADE = 0.4f

/**
 * Opens out of [crease] as [open] goes from 0 to 1, the way the device itself does: both halves
 * start facing each other and swing flat towards the viewer while the shade between them lifts.
 * The [shade] is the paper's own dark ink, because grey shadows make coloured paper look dirty.
 */
fun Modifier.openFromCrease(crease: Crease, shade: Color, open: () -> Float): Modifier =
    drawWithCache {
        val page = obtainGraphicsLayer()
        val halves = List(2) { obtainGraphicsLayer() }
        onDrawWithContent {
            val progress = open()
            if (progress >= 1f) {
                drawContent()
            } else if (progress > 0f) {
                page.record { this@onDrawWithContent.drawContent() }
                crease.split(size).forEachIndexed { index, half ->
                    val side = Half(half, crease.isVertical, isFirst = index == 0)
                    drawHalf(halves[index], page, side, shade, closed = 1f - progress)
                }
            }
        }
    }

/** Falls into shadow while another sheet lies [cover] of the way over it. */
fun Modifier.coveredBy(shade: Color, cover: () -> Float): Modifier = drawWithContent {
    drawContent()
    val covered = cover()
    if (covered > 0f) drawRect(shade, alpha = COVERED_SHADE * covered)
}

/** One side of a folded sheet: where it lies when flat, and which way it hinges. */
private class Half(val bounds: Rect, val isVertical: Boolean, val isFirst: Boolean)

private fun Crease.split(size: Size): List<Rect> = if (isVertical) {
    val x = (size.width * position).roundToInt().toFloat()
    listOf(Rect(0f, 0f, x, size.height), Rect(x, 0f, size.width, size.height))
} else {
    val y = (size.height * position).roundToInt().toFloat()
    listOf(Rect(0f, 0f, size.width, y), Rect(0f, y, size.width, size.height))
}

private fun DrawScope.drawHalf(
    layer: GraphicsLayer,
    page: GraphicsLayer,
    half: Half,
    shade: Color,
    closed: Float
) {
    val bounds = half.bounds
    layer.record(IntSize(ceil(bounds.width).toInt(), ceil(bounds.height).toInt())) {
        translate(-bounds.left, -bounds.top) { drawLayer(page) }
        drawShade(half, shade, closed)
    }
    layer.topLeft = IntOffset(bounds.left.toInt(), bounds.top.toInt())
    layer.clip = true
    layer.compositingStrategy = CompositingStrategy.Offscreen
    layer.cameraDistance = CAMERA
    val angle = EDGE_ON * closed * if (half.isFirst) 1f else -1f
    if (half.isVertical) {
        layer.pivotOffset = Offset(if (half.isFirst) bounds.width else 0f, bounds.height / 2)
        layer.rotationY = angle
    } else {
        layer.pivotOffset = Offset(bounds.width / 2, if (half.isFirst) bounds.height else 0f)
        layer.rotationX = -angle
    }
    drawLayer(layer)
}

/** Darkest in the valley of the fold, and darker overall on the half that faces away from the light. */
private fun DrawScope.drawShade(half: Half, shade: Color, closed: Float) {
    val overall = if (half.isFirst) LIT_SHADE else FAR_SHADE
    val towardsCrease =
        listOf(shade.copy(alpha = overall * closed), shade.copy(alpha = VALLEY_SHADE * closed))
    val colors = if (half.isFirst) towardsCrease else towardsCrease.reversed()
    val brush =
        if (half.isVertical) Brush.horizontalGradient(colors) else Brush.verticalGradient(colors)
    // Only where there is paper, so a card with rounded corners does not get a square shadow.
    drawRect(brush, blendMode = BlendMode.SrcAtop)
}
