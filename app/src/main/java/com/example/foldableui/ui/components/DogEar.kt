package com.example.foldableui.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** A rounded sheet whose top right corner has been folded away along a line [ear] long. */
class DogEarShape(private val radius: Dp, private val ear: Dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val r = with(density) { radius.toPx() }
        val fold = with(density) { ear.toPx() }
        return Outline.Generic(sheetWithoutCorner(size, r, fold))
    }
}

private fun sheetWithoutCorner(size: Size, r: Float, fold: Float) = Path().apply {
    val right = size.width
    val bottom = size.height
    // Until the fold is longer than the rounding, the corner is still partly round.
    val cut = maxOf(fold, r)
    val straightness = (fold / r).coerceIn(0f, 1f)
    moveTo(r, 0f)
    lineTo(right - cut, 0f)
    quadraticTo(right - cut / 2 * straightness, cut / 2 * straightness, right, cut)
    lineTo(right, bottom - r)
    arcTo(Rect(right - 2 * r, bottom - 2 * r, right, bottom), 0f, 90f, forceMoveTo = false)
    lineTo(r, bottom)
    arcTo(Rect(0f, bottom - 2 * r, 2 * r, bottom), 90f, 90f, forceMoveTo = false)
    lineTo(0f, r)
    arcTo(Rect(0f, 0f, 2 * r, 2 * r), 180f, 90f, forceMoveTo = false)
    close()
}

private const val TIP_ROUNDING = 0.28f
private const val EAR_SHADE = 0.16f

/** The folded-over corner itself: the back of the paper, with the shadow it throws on the front. */
fun DrawScope.drawEar(fold: Float, color: Color) {
    val left = size.width - fold
    val round = fold * TIP_ROUNDING
    val flap = Path().apply {
        moveTo(left, 0f)
        lineTo(size.width, fold)
        lineTo(left + round, fold)
        quadraticTo(left, fold, left, fold - round)
        close()
    }
    listOf(4.dp to 0.05f, 2.dp to 0.08f).forEach { (offset, alpha) ->
        translate(-offset.toPx() * 0.6f, offset.toPx()) { drawPath(flap, Color.Black, alpha) }
    }
    val towardsTip = Brush.linearGradient(
        colors = listOf(lerp(color, Color.White, EAR_SHADE), lerp(color, Color.Black, EAR_SHADE)),
        start = Offset(left + fold / 2, fold / 2),
        end = Offset(left, fold),
    )
    drawPath(flap, towardsTip)
}
