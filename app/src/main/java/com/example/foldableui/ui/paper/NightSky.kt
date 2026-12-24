package com.example.foldableui.ui.paper

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.random.Random

private class Star(val x: Float, val y: Float, val size: Float)

/** Always the same stars, and none in the upper left, where numbers are written on the sky. */
private val stars: List<Star> = Random(seed = 11).let { random ->
    generateSequence {
        Star(
            random.nextFloat(),
            random.nextFloat(),
            1f + random.nextFloat() * 1.6f
        )
    }
        .filterNot { it.x < 0.42f && it.y < 0.9f }
        .take(26).toList()
}

/** Small squares of paper standing on their corners, scattered over the top of the picture. */
fun DrawScope.drawStars(path: Path, sky: Size, color: Color, alpha: Float) {
    if (alpha <= 0f) return
    stars.forEach { star ->
        val half = star.size * density
        val middle = Offset(star.x * sky.width, star.y * sky.height)
        path.rewind()
        path.moveTo(middle.x, middle.y - half)
        path.lineTo(middle.x + half * 0.7f, middle.y)
        path.lineTo(middle.x, middle.y + half)
        path.lineTo(middle.x - half * 0.7f, middle.y)
        path.close()
        drawPath(path, color, alpha = alpha * 0.9f)
    }
}

/** Six days before it is full: lit on the right, with a sliver missing on the left. */
fun DrawScope.drawMoon(
    path: Path,
    middle: Offset,
    radius: Float,
    color: Color,
    sky: Color,
    alpha: Float
) {
    if (alpha <= 0f) return
    drawCircle(color, radius * 1.7f, middle, alpha = 0.08f * alpha)
    drawCircle(color, radius, middle, alpha = alpha)
    path.rewind()
    path.addOval(Rect(middle, radius))
    clipPath(path) {
        drawCircle(
            sky,
            radius * 1.1f,
            middle - Offset(radius * 1.72f, 0f),
            alpha = 0.8f * alpha
        )
    }
}
