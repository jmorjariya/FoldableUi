package com.example.foldableui.feature.kirigami

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin

private const val UPRIGHT = -90f
private const val DEGREES = 180f / PI.toFloat()

/** Keeps the soft edges of the paper off the edges of its picture. */
private const val PADDING = 2f

/** The paper reaches this far over its folds, so that no gap shows between two layers. */
private const val OVERLAP = 1.2f

/**
 * One layer of the packet as a white picture, to be tinted and drawn. An opening sheet shows up to
 * twelve layers and their shadows in every frame, and tracing all the cuts each time would be slow.
 */
@Immutable
internal class PaperPicture(wedge: Wedge, cuts: List<Cut>, radius: Float) {

    /** Where the tip of the paper is in the [image]. */
    val tip = Offset(ceil(sin(wedge.angle / 2) * radius) + PADDING, ceil(radius) + PADDING)
    val image = ImageBitmap((tip.x * 2).toInt(), (tip.y + PADDING).toInt())

    init {
        val slice = sliceOf(wedge, radius)
        Canvas(image).run {
            translate(tip.x, tip.y)
            drawPath(slice, Paint())
            drawPath(slice, Paint().apply { style = PaintingStyle.Stroke; strokeWidth = OVERLAP })
            val eraser = Paint().apply { blendMode = BlendMode.Clear }
            cuts.forEach { drawPath(outlineOf(it, wedge, radius), eraser) }
        }
    }
}

/** Draws the paper with its tip at the origin. */
internal fun DrawScope.drawPaper(paper: PaperPicture, color: Color, alpha: Float = 1f) =
    drawImage(paper.image, -paper.tip, alpha, colorFilter = ColorFilter.tint(color))

private fun sliceOf(wedge: Wedge, radius: Float) = Path().apply {
    val sweep = wedge.angle * DEGREES
    moveTo(0f, 0f)
    arcTo(Rect(Offset.Zero, radius), UPRIGHT - sweep / 2, sweep, forceMoveTo = false)
    close()
}

/** The line around a cut in pixels from the tip, drawn at [scale] of its size around its own middle. */
internal fun outlineOf(cut: Cut, wedge: Wedge, radius: Float, scale: Float = 1f): Path {
    val corners = cut.outline.map { wedge.place(it) * radius }
    val middle =
        Offset(corners.map { it.x }.average().toFloat(), corners.map { it.y }.average().toFloat())
    return Path().apply {
        corners.map { middle + (it - middle) * scale }.forEachIndexed { index, corner ->
            if (index == 0) moveTo(corner.x, corner.y) else lineTo(corner.x, corner.y)
        }
        close()
    }
}
