package com.example.foldableui.feature.atlas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.example.foldableui.ui.theme.Sheet
import com.example.foldableui.ui.theme.SheetColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Widths of what is printed on the map, in kilometres. */
private const val AVENUE = 0.05f
private const val LANE = 0.016f
private const val RIVER = 0.15f
private const val STREAM = 0.09f
private const val RAILWAY = 0.03f

/** Folded up, the strips of the map stand almost on their edges, and lean up and down in turn. */
private const val FOLDED_ANGLE = 1.45f
private const val LEAN = 0.4f

/** Names appear once the map is close enough to have room for them, in dp to a kilometre. */
private const val NAMES_FROM = 52f
private const val NAMES_FULL = 72f
private const val SHADE_STEPS = 4

private val Ribbon = 9.dp
private val Casing = 3.dp
private val Trail = 4.dp
private val Post = 7.dp
private val SoftEdge = 3.dp

internal class MapColors(sheet: SheetColors) {
    private val isDark = sheet.isDark
    val desk: Color = if (isDark) lerp(sheet.front, sheet.deep, 0.55f) else sheet.front
    val land: Color =
        if (isDark) lerp(sheet.deep, sheet.front, 0.34f) else lerp(sheet.ground, sheet.front, 0.08f)
    val street: Color = if (isDark) lerp(land, Color.White, 0.1f) else Color.White
    val garden: Color = lerp(land, Sheet.Matcha.front, if (isDark) 0.4f else 0.32f)
    val water: Color = if (isDark) lerp(Sheet.Cerulean.front, sheet.deep, 0.35f) else lerp(
        Sheet.Cerulean.front,
        Color.White,
        0.5f
    )
    val ink: Color = if (isDark) sheet.onGround else sheet.deep
    val route: Color = sheet.back
    val casing: Color = if (isDark) sheet.deep else Color.White
    val shade: Color = sheet.shadow

    /** How brightly the worn edges of the folds show. */
    val creaseLight: Float = if (isDark) 0.12f else 0.3f
    private val low = lerp(land, sheet.front, if (isDark) 0.35f else 0.24f)
    private val high = lerp(land, sheet.front, if (isDark) 0.9f else 0.7f)

    fun hill(height: Float, tone: Float): Color = lit(lerp(low, high, height), tone)

    fun lit(paper: Color, tone: Float): Color =
        if (tone >= 0f) lerp(paper, Color.White, tone * 0.5f) else lerp(paper, shade, -tone * 0.42f)
}

/** Everything that is printed on the sheet, in kilometres. Built once, and scaled while it is drawn. */
internal class PrintedMap {
    val hills: List<Facets> = foldHills()
    val avenues = lines(avenueLines.map { it.toList() })
    val lanes = lines(laneLines.map { it.toList() })
    val rivers = lines(listOf(kamo, katsura))
    val stream = lines(listOf(takano))
    val railways = lines(railwayLines)

    private fun lines(all: List<List<Offset>>) = Path().apply { all.forEach { add(it) } }
}

private fun Path.add(line: List<Offset>) =
    line.forEachIndexed { index, point ->
        if (index == 0) moveTo(
            point.x,
            point.y
        ) else lineTo(point.x, point.y)
    }

/** Draws the map as [camera] sees it through [port]. */
internal class MapDrawing(
    private val scope: DrawScope,
    private val map: PrintedMap,
    private val colors: MapColors,
    private val camera: Camera,
    private val port: Viewport,
) {
    private val origin = camera.project(Offset.Zero, port)

    /** One pixel, measured in kilometres. */
    private val pixel = 1f / camera.scale

    /** Pulls the map open like an accordion as [open] goes from 0 to 1, and then leaves it lying flat. */
    fun unfolding(open: Float, draw: () -> Unit) {
        if (open >= 1f) return draw()
        val angle = (1f - open) * FOLDED_ANGLE
        val narrow = cos(angle)
        val lean = sin(angle) * LEAN
        val middle = port.size.width / 2
        val strip = FOLD_WIDTH * camera.scale
        repeat((mapSheet.width / FOLD_WIDTH).roundToInt()) { index ->
            val left = origin.x + mapSheet.left * camera.scale + index * strip
            val leansUp = index % 2 == 0
            val slope = if (leansUp) -lean else lean
            val start = if (leansUp) 0f else -lean * strip
            val folded = Matrix().apply {
                values[Matrix.ScaleX] = narrow
                values[Matrix.TranslateX] = middle * (1f - narrow)
                values[Matrix.SkewY] = slope
                values[Matrix.TranslateY] = start - slope * left
            }
            scope.withTransform({
                transform(folded); clipRect(
                left,
                -Float.MAX_VALUE,
                left + strip,
                Float.MAX_VALUE
            )
            }) {
                draw()
                val tint = if (leansUp) Color.White else colors.shade
                drawRect(
                    tint,
                    Offset(left, -strip * 9),
                    Size(strip, strip * 18),
                    alpha = sin(angle) * if (leansUp) 0.2f else 0.42f
                )
            }
        }
    }

    /** The paper itself, lying on the desk with a soft edge of shade around it. */
    fun sheet() {
        val (left, top) = camera.project(mapSheet.topLeft, port)
        val size = mapSheet.size * camera.scale
        (1..SHADE_STEPS).forEach { step ->
            val reach = with(scope) { SoftEdge.toPx() } * step
            scope.drawRect(
                colors.shade,
                Offset(left - reach, top - reach),
                Size(size.width + reach * 2, size.height + reach * 2),
                alpha = 0.07f
            )
        }
        print()
    }

    private fun print() = scope.withTransform({
        translate(origin.x, origin.y)
        scale(camera.scale, camera.scale, pivot = Offset.Zero)
        clipRect(mapSheet.left, mapSheet.top, mapSheet.right, mapSheet.bottom)
    }) {
        drawRect(colors.land, mapSheet.topLeft, mapSheet.size)
        drawPath(map.lanes, colors.street, alpha = 0.55f, style = Stroke(LANE))
        gardens.forEach { drawRect(colors.garden, it.topLeft, it.size) }
        drawPath(map.avenues, colors.street, style = Stroke(AVENUE, cap = StrokeCap.Round))
        drawPath(map.rivers, colors.water, style = Stroke(RIVER, join = StrokeJoin.Bevel))
        drawPath(map.stream, colors.water, style = Stroke(STREAM, join = StrokeJoin.Bevel))
        drawPath(map.railways, colors.ink, alpha = 0.32f, style = Stroke(RAILWAY))
        map.hills.forEach { facets ->
            val color = colors.hill(facets.height, facets.tone)
            drawPath(facets.path, color)
            drawPath(facets.path, color, style = Stroke(pixel, join = StrokeJoin.Round))
        }
        creases()
    }

    /** Opened many times before: the panels no longer lie quite flat, and the folds have worn. */
    private fun DrawScope.creases() {
        val columns = (mapSheet.width / FOLD_WIDTH).roundToInt()
        val rows = (mapSheet.height / FOLD_HEIGHT).roundToInt()
        repeat(columns * rows) { panel ->
            val (row, column) = panel / columns to panel % columns
            val corner = mapSheet.topLeft + Offset(column * FOLD_WIDTH, row * FOLD_HEIGHT)
            val isLit = (row + column) % 2 == 0
            drawRect(
                if (isLit) Color.White else colors.shade,
                corner,
                Size(FOLD_WIDTH, FOLD_HEIGHT),
                alpha = if (isLit) colors.creaseLight / 3 else 0.05f
            )
        }
        val width = 1.5f * scope.density * pixel
        (1 until columns).forEach {
            fold(
                Offset(mapSheet.left + it * FOLD_WIDTH, mapSheet.top),
                Offset(0f, mapSheet.height),
                width
            )
        }
        (1 until rows).forEach {
            fold(
                Offset(mapSheet.left, mapSheet.top + it * FOLD_HEIGHT),
                Offset(mapSheet.width, 0f),
                width
            )
        }
    }

    private fun DrawScope.fold(from: Offset, along: Offset, width: Float) {
        val beside = Offset(width / 2, width / 2)
        drawLine(
            Color.White,
            from - beside,
            from + along - beside,
            width,
            alpha = colors.creaseLight
        )
        drawLine(colors.shade, from + beside, from + along + beside, width, alpha = 0.12f)
    }

    /** Prints the [names], except for those that would lie under the clock in the [statusBar]. */
    fun names(names: List<Pair<MapName, TextLayoutResult>>, statusBar: Float) {
        val shown =
            ((camera.scale / scope.density - NAMES_FROM) / (NAMES_FULL - NAMES_FROM)).coerceIn(
                0f,
                1f
            )
        if (shown == 0f) return
        names.forEach { (name, text) ->
            val at = camera.project(name.at, port)
            val size = text.size.toSize()
            val ink = shown * name.shareShown(at.y, size, statusBar)
            scope.rotate(name.degrees, at) {
                drawText(
                    text,
                    colors.ink,
                    at - size.center,
                    alpha = 0.62f * ink
                )
            }
        }
    }

    /** The whole way as a dotted line, solid where the boat has been, and the last stretch as a strip of paper. */
    fun route(route: Route, boat: Float) = with(scope) {
        val dots = PathEffect.dashPathEffect(floatArrayOf(0.1f, Trail.toPx() * 2.2f))
        trace(route.between(boat, route.legs.size.toFloat()), Trail.toPx(), dots)
        trace(route.between(0f, boat - 1f), Trail.toPx())
        val strip = route.between(boat - 1f, boat)
        trace(strip, (Ribbon + Casing * 2).toPx(), color = colors.casing)
        strip.zipWithNext().forEach { (from, to) ->
            drawFold(
                camera.project(from, port),
                camera.project(to, port)
            )
        }
        route.stops.map { camera.project(it.at, port) }.forEach { stop ->
            drawCircle(colors.route, Post.toPx(), stop)
            drawCircle(colors.casing, Post.toPx() - Casing.toPx(), stop)
        }
    }

    private fun trace(
        way: List<Offset>,
        width: Float,
        effect: PathEffect? = null,
        color: Color = colors.route
    ) {
        if (way.size < 2) return
        val path = Path().apply { add(way.map { camera.project(it, port) }) }
        scope.drawPath(
            path,
            color,
            style = Stroke(
                width,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = effect
            )
        )
    }

    /** One straight piece of the strip. It is folded wherever it turns, so each piece gets a light of its own. */
    private fun DrawScope.drawFold(from: Offset, to: Offset) {
        val way = to - from
        val length = way.getDistance()
        if (length < 0.5f) return
        val tone = cos(atan2(way.y, way.x) + PI.toFloat() / 4)
        drawLine(colors.lit(colors.route, tone * 0.5f), from, to, Ribbon.toPx(), StrokeCap.Round)
    }
}
