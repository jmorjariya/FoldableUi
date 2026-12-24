package com.example.foldableui.feature.move

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.drawFacets
import com.example.foldableui.ui.theme.Sheet
import com.example.foldableui.ui.theme.SheetColors
import com.example.foldableui.ui.theme.colors
import kotlin.math.abs

/** The fox needs this much sky above the summit. */
private val Headroom = 48.dp
private val LabelGap = 6.dp

/** Metres above the sea at the upper edge of the mountain, and those with a line across the sky. */
private const val TOP = 240f
private val heightLines = listOf(100, 200)

/** A torii on the trail: at which kilometre, and how tall it is. */
private class Gate(val kilometre: Float, val isSmall: Boolean)

/** One at every stop on the way up, and a row of small ones where the thousand gates stand. */
private val gates: List<Gate> = (0..5).map { Gate(0.33f + it * 0.05f, isSmall = true) } +
        climb.stops.filter { it.share <= climb.summit.share }
            .map { Gate(it.share * climb.length, isSmall = false) }
private val GateSize = 22.dp
private val SmallGateSize = 15.dp

/** How far away the fox is, as a share of the trail, when a gate begins to make room and take on its colour. */
private const val NEAR = 0.04f

/** The darkest facets would otherwise be nearly black. */
private const val CONTRAST = 0.8f

private const val AHEAD = 0.72f
private const val SUN_X = 0.17f
private val SunRadius = 30.dp

/** The mountain at one size, with its labels, ready to be drawn over and over. */
internal class Scene(val size: Size, density: Density, measure: (String) -> TextLayoutResult) {
    val kilometres: List<TextLayoutResult> =
        (0..climb.length.toInt()).map { measure(if (it == climb.length.toInt()) "$it km" else "$it") }
    val heights: List<Pair<Int, TextLayoutResult>> = heightLines.map { it to measure("$it m") }
    val labelTop = (size.height - kilometres.first().size.height).coerceAtLeast(1f)
    val sea = labelTop - with(density) { LabelGap.toPx() }
    val sky = with(density) { Headroom.toPx() }.coerceAtMost(sea / 2)
    val slopes: List<Slopes> = foldMountain(climb, TOP, Size(size.width, sea - sky))

    fun level(metres: Float): Float = lerp(sea, sky, metres / TOP)

    fun ridge(share: Float): Offset =
        Offset(size.width * share.coerceIn(0f, 1f), level(climb.at(share).height))

    /** Where the label of a [kilometre] begins. It is centred under its mark, except where that would reach over an edge. */
    fun labelStart(kilometre: Int): Float {
        val label = kilometres[kilometre].size.width
        return (size.width * kilometre / climb.length - label / 2f).coerceAtMost(size.width - label)
            .coerceAtLeast(0f)
    }
}

/** Everything but the fox, who is at [along] on the trail. The mountain stands up as [rise] goes to 1. */
internal fun DrawScope.drawScene(
    scene: Scene,
    path: Path,
    along: Float,
    rise: Float,
    sheet: SheetColors
) {
    drawSun(scene, along, rise, sheet)
    drawHeights(scene, sheet)
    scale(1f, rise, Offset(0f, scene.sea)) {
        val x = size.width * along
        clipRect(right = x) { drawMountain(scene, path, sheet, haze = 0f) }
        clipRect(left = x) { drawMountain(scene, path, sheet, haze = AHEAD) }
        gates.forEach { drawGate(scene, path, it, along, sheet) }
    }
    drawMist(scene, sheet)
    drawKilometres(scene, sheet)
}

/** It rises through the morning, behind everything else. */
private fun DrawScope.drawSun(scene: Scene, along: Float, rise: Float, sheet: SheetColors) {
    val height =
        lerp(scene.level(TOP * 0.3f), scene.level(TOP * 0.94f), along) + (1f - rise) * scene.sky
    drawCircle(
        lerp(sheet.ground, Sheet.Persimmon.front, if (sheet.isDark) 0.72f else 0.34f),
        SunRadius.toPx(),
        Offset(size.width * SUN_X, height)
    )
}

private fun DrawScope.drawHeights(scene: Scene, sheet: SheetColors) {
    scene.heights.forEach { (metres, label) ->
        val y = scene.level(metres.toFloat())
        drawLine(sheet.line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        drawText(
            label,
            sheet.onGroundSoft,
            Offset(size.width - label.size.width, y - label.size.height)
        )
    }
}

private fun DrawScope.drawMountain(scene: Scene, path: Path, sheet: SheetColors, haze: Float) {
    val seam = Stroke(0.6.dp.toPx(), join = StrokeJoin.Round)
    translate(top = scene.sky) {
        scene.slopes.forEach { slopes ->
            val color =
                lerp(sheet.facet(slopes.tone * CONTRAST, backness = 0.16f), sheet.ground, haze)
            drawPath(slopes.path, color)
            drawPath(slopes.path, color, style = seam)
        }
    }
    path.rewind()
    climb.readings.forEachIndexed { index, reading ->
        val at = scene.ridge(reading.kilometres / climb.length)
        if (index == 0) path.moveTo(at.x, at.y) else path.lineTo(at.x, at.y)
    }
    drawPath(
        path,
        lerp(sheet.onGround, sheet.ground, haze),
        style = Stroke(2.dp.toPx(), join = StrokeJoin.Round)
    )
}

/** Plain paper until the fox comes past, vermilion from then on. It folds down while the fox stands in front of it. */
private fun DrawScope.drawGate(
    scene: Scene,
    path: Path,
    gate: Gate,
    along: Float,
    sheet: SheetColors
) {
    val share = gate.kilometre / climb.length
    val away = (along - share) / NEAR
    val dyed = (away + 1f).coerceIn(0f, 1f)
    val vermilion = Sheet.Vermilion.colors(sheet.isDark)
    val plain = lerp(sheet.line, sheet.onGroundSoft, 0.3f)
    val colors = vermilion.copy(
        front = lerp(plain, vermilion.front, dyed),
        deep = lerp(plain, vermilion.deep, dyed)
    )
    val side = (if (gate.isSmall) SmallGateSize else GateSize).toPx() * abs(away).coerceAtMost(1f)
    val foot = scene.ridge(share)
    drawFacets(
        Figures.Torii.facets,
        colors,
        light = 0f,
        path,
        Offset(foot.x - side / 2, foot.y - side * 0.95f),
        side
    )
}

/** The foot of the mountain fades into the page. */
private fun DrawScope.drawMist(scene: Scene, sheet: SheetColors) {
    val from = scene.level(TOP * 0.3f)
    val mist = Brush.verticalGradient(
        listOf(
            sheet.ground.copy(alpha = 0f),
            sheet.ground.copy(alpha = 0.86f)
        ), from, scene.sea
    )
    drawRect(mist, Offset(-1f, from), Size(size.width + 2f, scene.sea - from + 1f))
}

private fun DrawScope.drawKilometres(scene: Scene, sheet: SheetColors) {
    drawLine(sheet.line, Offset(0f, scene.sea), Offset(size.width, scene.sea), 1.dp.toPx())
    scene.kilometres.forEachIndexed { kilometre, label ->
        drawText(label, sheet.onGroundSoft, Offset(scene.labelStart(kilometre), scene.labelTop))
    }
}
