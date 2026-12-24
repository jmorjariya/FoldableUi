package com.example.foldableui.ui.paper

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.theme.Orime

private const val SHADOW_ALPHA = 0.42f

/** The soft shadow of paper held [height] above the sheet behind it. [draw] fills the shape of that paper. */
@Composable
fun PaperShadow(modifier: Modifier = Modifier, height: Dp = 14.dp, draw: DrawScope.() -> Unit) =
    Canvas(
        modifier
            .offset(y = height)
            .graphicsLayer { alpha = SHADOW_ALPHA }
            .blur(height, BlurredEdgeTreatment.Unbounded),
        draw,
    )

/** The shadow of a folded [figure]. Goes underneath a [FoldedPaper]. */
@Composable
fun FigureShadow(
    figure: PaperFigure,
    modifier: Modifier = Modifier,
    color: Color = Orime.sheet.shadow,
    from: PaperFigure = Figures.Square,
    height: Dp = 14.dp,
    progress: () -> Float = { 1f },
) {
    val path = remember { Path() }
    PaperShadow(modifier, height) {
        val side = size.minDimension
        val topLeft = Offset((size.width - side) / 2, (size.height - side) / 2)
        facetsBetween(from, figure, progress()).forEach { facet ->
            path.trace(facet, topLeft, side)
            drawPath(path, color)
        }
    }
}
