package com.example.foldableui.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A tick drawn in one stroke as [drawn] goes from 0 to 1. */
@Composable
internal fun Tick(color: Color, drawn: () -> Float, size: Dp = 24.dp) {
    Canvas(Modifier.size(size)) {
        if (drawn() <= 0.01f) return@Canvas
        val whole = Path().apply {
            moveTo(this@Canvas.size.width * 0.18f, this@Canvas.size.height * 0.54f)
            lineTo(this@Canvas.size.width * 0.41f, this@Canvas.size.height * 0.76f)
            lineTo(this@Canvas.size.width * 0.84f, this@Canvas.size.height * 0.27f)
        }
        val measure = PathMeasure().apply { setPath(whole, forceClosed = false) }
        val visible = Path()
        measure.getSegment(
            0f,
            measure.length * drawn().coerceAtMost(1f),
            visible,
            startWithMoveTo = true
        )
        val stroke = this.size.minDimension / 8
        drawPath(
            visible,
            color,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
