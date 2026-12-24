package com.example.foldableui.ui.paper

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/** A tree folded once down the middle, so that its two halves catch the light differently. */
fun DrawScope.drawPaperTree(
    path: Path,
    foot: Offset,
    height: Float,
    left: Color,
    right: Color,
    trunk: Color
) {
    drawLine(trunk, foot, foot - Offset(0f, height * 0.3f), height * 0.05f)
    drawHalves(path, left, right) { side ->
        moveTo(foot.x, foot.y - height)
        lineTo(foot.x + side * height * 0.27f, foot.y - height * 0.72f)
        lineTo(foot.x + side * height * 0.34f, foot.y - height * 0.4f)
        lineTo(foot.x, foot.y - height * 0.16f)
    }
}

/** Draws a figure that is the same on both sides, once for the left (-1) and once for the right (1). */
fun DrawScope.drawHalves(path: Path, left: Color, right: Color, half: Path.(side: Float) -> Unit) {
    listOf(-1f to left, 1f to right).forEach { (side, color) ->
        path.rewind()
        path.half(side)
        path.close()
        drawPath(path, color)
    }
}
