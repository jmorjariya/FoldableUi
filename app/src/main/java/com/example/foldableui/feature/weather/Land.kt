package com.example.foldableui.feature.weather

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.min

/** Land is never taller than this for its width. In a tall picture there is more sky, not steeper hills. */
private const val TALLEST_LAND = 1.55f

/** A row of hills cut from one sheet. The points run from left to right as shares of the land. */
private class Ridge(val distance: Float, vararg points: Pair<Float, Float>) {
    val edge: List<Offset> = points.map { (x, y) -> Offset(x, y) }

    fun heightAt(x: Float): Float {
        val (from, to) = edge.zipWithNext().first { (_, to) -> x <= to.x }
        return lerp(from.y, to.y, (x - from.x) / (to.x - from.x))
    }
}

private val hills = listOf(
    Ridge(1f, 0f to 0.62f, 0.12f to 0.55f, 0.24f to 0.60f, 0.38f to 0.50f, 0.52f to 0.585f, 0.66f to 0.52f, 0.8f to 0.60f, 0.92f to 0.54f, 1f to 0.58f),
    Ridge(0.62f, 0f to 0.70f, 0.14f to 0.63f, 0.3f to 0.72f, 0.46f to 0.62f, 0.6f to 0.705f, 0.75f to 0.64f, 0.9f to 0.72f, 1f to 0.68f),
)
private val foothill = Ridge(0.3f, 0f to 0.83f, 0.2f to 0.75f, 0.38f to 0.84f, 0.56f to 0.78f, 0.74f to 0.835f, 0.9f to 0.79f, 1f to 0.84f)
private val foreground = Ridge(0f, 0f to 0.93f, 0.28f to 0.89f, 0.62f to 0.945f, 1f to 0.90f)

/** A tree in the foreground: how tall it is as a share of the land, and how far it has turned from gold to red. */
private class Tree(val x: Float, val height: Float, val red: Float)

private val trees = listOf(
    Tree(0.05f, 0.115f, 0.85f), Tree(0.12f, 0.085f, 0.2f), Tree(0.20f, 0.10f, 0.55f), Tree(0.47f, 0.075f, 0f),
    Tree(0.54f, 0.105f, 0.7f), Tree(0.62f, 0.085f, 0.25f), Tree(0.70f, 0.10f, 1f), Tree(0.90f, 0.12f, 0.1f), Tree(0.97f, 0.09f, 0.65f),
)

private const val PAGODA_X = 0.8f
private const val PAGODA_FOOT = 0.93f
private const val PAGODA_HEIGHT = 0.27f
private const val STOREYS = 5

/** From a share of the land, which rests on the lower edge, to a place in the picture. */
internal fun DrawScope.landY(share: Float): Float = size.height - (1f - share) * landHeight
internal val DrawScope.landHeight: Float get() = min(size.height, size.width * TALLEST_LAND)

/** Hills from the furthest to the nearest, with [behindTown] between them, then the pagoda among its trees. */
internal fun DrawScope.drawLand(path: Path, colors: SceneColors, sunX: Float, behindTown: DrawScope.() -> Unit) {
    hills.forEach { drawRidge(path, it, colors, sunX) }
    behindTown()
    drawRidge(path, foothill, colors, sunX)
    drawPagoda(path, colors)
    trees.forEach { drawTree(path, it, colors) }
    drawRidge(path, foreground, colors, sunX)
}

/** Each slope is a facet of its own, so the light moves over the hills with the sun. */
private fun DrawScope.drawRidge(path: Path, ridge: Ridge, colors: SceneColors, sunX: Float) {
    val edge = Offset(0f, 2.5f * density)
    ridge.edge.zipWithNext { from, to ->
        val start = Offset(from.x * size.width, landY(from.y))
        val end = Offset(to.x * size.width, landY(to.y))
        drawSlope(path, start - edge, end - edge, colors.dark.copy(alpha = 0.16f))
        val sunSide = ((sunX - (start.x + end.x) / 2) / size.width * 2f).coerceIn(-1f, 1f)
        drawSlope(path, start, end, colors.slope(ridge.distance, facing = if (end.y > start.y) sunSide else -sunSide))
    }
}

private fun DrawScope.drawSlope(path: Path, start: Offset, end: Offset, color: Color) {
    path.rewind()
    path.moveTo(start.x, start.y)
    // A hair wider than it is, so that no light shows between two slopes.
    path.lineTo(end.x + 0.6f, end.y)
    path.lineTo(end.x + 0.6f, size.height)
    path.lineTo(start.x, size.height)
    path.close()
    drawPath(path, color)
}

/** Folded once down the middle: the left half in the light, the right half in shade. */
private fun DrawScope.drawTree(path: Path, tree: Tree, colors: SceneColors) {
    val foot = Offset(tree.x * size.width, landY(foreground.heightAt(tree.x)))
    val height = tree.height * landHeight
    val (left, right) = colors.leaves(tree.red)
    drawLine(colors.dark, foot, foot - Offset(0f, height * 0.3f), height * 0.05f)
    drawHalves(path, left, right) { side ->
        moveTo(foot.x, foot.y - height)
        lineTo(foot.x + side * height * 0.27f, foot.y - height * 0.72f)
        lineTo(foot.x + side * height * 0.34f, foot.y - height * 0.4f)
        lineTo(foot.x, foot.y - height * 0.16f)
    }
}

/** Draws a figure that is the same on both sides, once for the left (-1) and once for the right (1). */
private fun DrawScope.drawHalves(path: Path, left: Color, right: Color, half: Path.(side: Float) -> Unit) {
    listOf(-1f to left, 1f to right).forEach { (side, color) ->
        path.rewind()
        path.half(side)
        path.close()
        drawPath(path, color)
    }
}

/** Five storeys, each a little narrower than the one below. Lamps are lit behind the windows at night. */
private fun DrawScope.drawPagoda(path: Path, colors: SceneColors) {
    val height = landHeight * PAGODA_HEIGHT
    val storey = height * 0.17f
    val middle = size.width * PAGODA_X
    val wood = lerp(colors.land(0f), colors.dark, 0.35f)
    val roof = lerp(wood, colors.land(0.5f), 0.4f)
    val foot = landY(PAGODA_FOOT)
    repeat(STOREYS) { index ->
        val floor = foot - storey * index
        val body = height * (0.3f - index * 0.034f)
        drawRect(wood, Offset(middle - body / 2, floor - storey), Size(body, storey))
        if (colors.light.night > 0f) drawWindows(middle, floor, body, storey, colors)
        drawRoof(path, Offset(middle, floor - storey * 0.62f), body, storey, roof, wood)
    }
    drawRect(wood, Offset(middle - density, foot - storey * STOREYS - height * 0.13f), Size(2f * density, height * 0.14f))
}

private fun DrawScope.drawWindows(middle: Float, floor: Float, body: Float, storey: Float, colors: SceneColors) {
    val pane = Size(body * 0.16f, storey * 0.34f)
    listOf(-0.28f, 0f, 0.28f).forEach { at ->
        drawRect(colors.lamp, Offset(middle + body * at - pane.width / 2, floor - pane.height * 1.15f), pane, alpha = colors.light.night)
    }
}

/** Curved up at both ends. */
private fun DrawScope.drawRoof(path: Path, eaves: Offset, body: Float, storey: Float, left: Color, right: Color) =
    drawHalves(path, left, right) { side ->
        moveTo(eaves.x, eaves.y - storey * 0.62f)
        lineTo(eaves.x + side * body * 0.42f, eaves.y - storey * 0.5f)
        lineTo(eaves.x + side * body * 0.95f, eaves.y - storey * 0.12f)
        lineTo(eaves.x + side * body * 0.5f, eaves.y + storey * 0.06f)
        lineTo(eaves.x, eaves.y + storey * 0.06f)
    }
