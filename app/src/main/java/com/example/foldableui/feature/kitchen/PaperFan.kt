package com.example.foldableui.feature.kitchen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SheetColors
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val PLEATS = 28
private const val OPEN_RADIANS = 3.0f
private const val SHUT_RADIANS = 0.12f
private const val DEGREES = 57.29578f

/** Where the paper starts, and the disc printed on it, as shares of the fan's radius. */
private const val PAPER_START = 0.36f
private const val DISC_MIDDLE = 0.69f
private const val DISC_RADIUS = 0.215f

/** The speed of the first swing when the time is up, in degrees a second. */
private const val SWING = 420f

/**
 * A folding fan that stands for the time left: wide open at the start and shut once it is up. Its
 * pleats get steeper as it closes, so the shade between them deepens. When it falls shut it swings.
 */
@Composable
internal fun PaperFan(share: Float, isTimeUp: Boolean, modifier: Modifier = Modifier) {
    val sheet = Orime.sheet
    val entrance = LocalEntrance.current
    val left by animateFloatAsState(share, Motion.settle(), label = "fan")
    val swing = rememberSwing(isTimeUp)
    val path = remember { Path() }
    Canvas(modifier) {
        val radius = min(size.width / 2, size.height * 0.94f)
        val pivot = Offset(center.x, (size.height + radius) / 2 - radius * 0.02f)
        val open = (left * Motion.Unfold.transform(entrance())).coerceIn(0f, 1f)
        drawTrack(pivot, radius, sheet.onGround)
        rotate(swing.value, pivot) { FanDrawing(this, path, pivot, radius, open, sheet).draw() }
    }
}

@Composable
private fun rememberSwing(isTimeUp: Boolean): Animatable<Float, AnimationVector1D> {
    val angle = remember { Animatable(0f) }
    LaunchedEffect(isTimeUp) {
        val swing = spring<Float>(dampingRatio = 0.14f, stiffness = 420f)
        if (isTimeUp) angle.animateTo(0f, swing, initialVelocity = SWING) else angle.animateTo(
            0f,
            Motion.settle()
        )
    }
    return angle
}

/** How far the fan reaches when it is wide open. */
private fun DrawScope.drawTrack(pivot: Offset, radius: Float, color: Color) {
    val width = radius * (1f - PAPER_START)
    val middle = radius - width / 2
    val sweep = OPEN_RADIANS * DEGREES
    drawArc(
        color = color,
        startAngle = -90f - sweep / 2,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = pivot - Offset(middle, middle),
        size = Size(middle * 2, middle * 2),
        alpha = 0.1f,
        style = Stroke(width),
    )
}

private class FanDrawing(
    private val scope: DrawScope,
    private val path: Path,
    private val pivot: Offset,
    private val radius: Float,
    open: Float,
    private val sheet: SheetColors,
) {
    private val span = lerp(SHUT_RADIANS, OPEN_RADIANS, open)
    private val steepness = lerp(0.42f, 0.13f, open)

    fun draw() {
        repeat(PLEATS) { index ->
            fun shaded(color: Color) =
                if (index % 2 == 0) lerp(color, Color.White, steepness * 0.4f) else lerp(
                    color,
                    sheet.onFront,
                    steepness
                )
            strip(
                index,
                shaded(sheet.front)
            ) { edge -> PAPER_START to if (edge % 2 == 0) 1f else 0.972f }
            strip(index, shaded(sheet.ground)) { edge -> discAt(edge) }
        }
        (0..PLEATS step 2).forEach { stick(it, reach = PAPER_START, width = 1.6f) }
        listOf(0, PLEATS).forEach { stick(it, reach = 1f, width = 4f) }
        scope.drawCircle(sheet.front, radius * 0.035f, pivot)
    }

    /** The part of one pleat that lies between two distances from the pivot, given for each of its edges. */
    private fun strip(index: Int, color: Color, between: (edge: Int) -> Pair<Float, Float>) {
        val (nearLeft, farLeft) = between(index)
        val (nearRight, farRight) = between(index + 1)
        if (farLeft == nearLeft && farRight == nearRight) return
        path.rewind()
        listOf(
            at(index, nearLeft),
            at(index, farLeft),
            at(index + 1, farRight),
            at(index + 1, nearRight)
        ).forEachIndexed { corner, point ->
            if (corner == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        path.close()
        scope.drawPath(path, color)
    }

    /** The disc is printed on the open fan, so it is squeezed together with the pleats. */
    private fun discAt(edge: Int): Pair<Float, Float> {
        val angle = (edge / PLEATS.toFloat() - 0.5f) * OPEN_RADIANS
        val across = DISC_MIDDLE * sin(angle)
        val middle = DISC_MIDDLE * cos(angle)
        val half = sqrt((DISC_RADIUS * DISC_RADIUS - across * across).coerceAtLeast(0f))
        return middle - half to middle + half
    }

    private fun stick(edge: Int, reach: Float, width: Float) =
        scope.drawLine(
            sheet.onFront,
            pivot,
            at(edge, reach),
            width * scope.density,
            StrokeCap.Round
        )

    private fun at(edge: Int, distance: Float): Offset {
        val angle = (edge / PLEATS.toFloat() - 0.5f) * span
        return Offset(
            pivot.x + sin(angle) * distance * radius,
            pivot.y - cos(angle) * distance * radius
        )
    }
}
