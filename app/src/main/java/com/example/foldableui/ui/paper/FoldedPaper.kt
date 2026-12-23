package com.example.foldableui.ui.paper

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SheetColors

/** Neighbouring facets are anti-aliased separately; this thin outline closes the hairline between them. */
private val seam = 0.75.dp

/**
 * An origami [figure] folded from a flat sheet. [progress] runs from the [from] figure (the flat
 * square unless told otherwise) to the finished one; [light] is how far the light has turned, in radians.
 */
@Composable
fun FoldedPaper(
    figure: PaperFigure,
    modifier: Modifier = Modifier,
    colors: SheetColors = Orime.sheet,
    from: PaperFigure = Figures.Square,
    light: () -> Float = { 0f },
    progress: () -> Float = { 1f },
) {
    val path = remember { Path() }
    Canvas(modifier) {
        val side = size.minDimension
        val topLeft = Offset((size.width - side) / 2, (size.height - side) / 2)
        drawFacets(facetsBetween(from, figure, progress()), colors, light(), path, topLeft, side)
    }
}

/** Paints [facets] into the square at [topLeft]. [path] is scratch space so animation does not allocate one per facet. */
fun DrawScope.drawFacets(
    facets: List<Facet>,
    colors: SheetColors,
    light: Float,
    path: Path,
    topLeft: Offset = Offset.Zero,
    side: Float = size.minDimension,
) {
    val outline = Stroke(width = seam.toPx(), join = StrokeJoin.Round)
    facets.forEach { facet ->
        path.trace(facet, topLeft, side)
        val color = colors.facet(facet.litBy(light), facet.backness)
        drawPath(path, color)
        drawPath(path, color, style = outline)
    }
}

/** Replaces this path with the outline of [facet] on a sheet [side] wide whose corner is at [topLeft]. */
internal fun Path.trace(facet: Facet, topLeft: Offset, side: Float) {
    rewind()
    facet.corners.forEachIndexed { i, corner ->
        val point = topLeft + corner * (side / GRID)
        if (i == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
    }
    close()
}
