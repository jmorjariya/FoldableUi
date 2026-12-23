package com.example.foldableui.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.GRID
import com.example.foldableui.ui.paper.facetsBetween
import kotlin.math.abs

private const val CYCLE_MILLIS = 1300
private const val QUARTER_TURN = 90f

/** Waiting, in this app, is a square of paper folding and unfolding itself. */
@Composable
fun FoldLoader(color: Color, modifier: Modifier = Modifier) {
    val cycle by rememberInfiniteTransition(label = "loader").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(CYCLE_MILLIS, easing = LinearEasing)),
        label = "cycle",
    )
    val path = remember { Path() }
    Canvas(modifier.size(24.dp)) {
        // Folds during the first half of the cycle and opens again during the second.
        val fold = FastOutSlowInEasing.transform(1f - abs(cycle * 2f - 1f))
        rotate(QUARTER_TURN * FastOutSlowInEasing.transform(cycle)) {
            facetsBetween(Figures.Square, Figures.Pinwheel, fold).forEach { facet ->
                path.rewind()
                facet.corners.forEachIndexed { i, corner ->
                    val x = corner.x / GRID * size.width
                    val y = corner.y / GRID * size.height
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, color, alpha = (0.68f + facet.tone * 0.4f).coerceIn(0.3f, 1f))
            }
        }
    }
}
