package com.example.foldableui.feature.weather

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import com.example.foldableui.day.minutesAt
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.drawFacets
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SheetColors
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val WEATHER_MILLIS = 900
private const val RAIN_MILLIS = 900

/** The way of the sun and the moon across the picture, as shares of its width. */
private class Arc(val start: Float, val width: Float)

/** Numbers are written on the sky to the left of the arc. In a tall picture they are far above it, so it can be wider. */
private val besideNumbers = Arc(start = 0.42f, width = 0.53f)
private val belowNumbers = Arc(start = 0.12f, width = 0.76f)
private const val TALL = 1.3f

/** An arc is never higher than this for its width. */
private const val STEEPEST = 1.15f
internal const val HORIZON = 0.62f

/** How high the sun stands at noon, as a share of the sky over the horizon. */
private const val ARC_HEIGHT = 0.68f
private const val ARC_STEPS = 48

/** Low enough for the hills to hide the sun. */
private const val HIDDEN = 0.84f

/** Where the sheets of sky are cut, each a little lower than the last. */
private val skyEdges = listOf(0f, 0.375f, 0.445f, 0.51f, 0.565f)
/** Kyoto cut from paper, under the sky of the day and the moment that [weather] is at. */
@Composable
internal fun Landscape(weather: WeatherState, modifier: Modifier = Modifier) {
    val sheet = Orime.sheet
    val entrance = LocalEntrance.current
    val sky = weather.forecast.sky
    val minute by animateFloatAsState(weather.minute, Motion.settle(), label = "minute")
    val cloud by animateFloatAsState(sky.cloud, tween(WEATHER_MILLIS), label = "cloud")
    val rain by animateFloatAsState(sky.rain, tween(WEATHER_MILLIS), label = "rain")
    val fall by if (sky.rain > 0f) rememberFall() else remember { mutableFloatStateOf(0f) }
    val path = remember { Path() }
    Canvas(modifier.clipToBounds()) {
        // While the screen opens the sun climbs from the hills to where it is now.
        val now = lerp(minutesAt(sunrise).toFloat(), minute, Motion.Unfold.transform(entrance()))
        val colors = SceneColors(lightAt(now), cloud)
        drawSky(path, colors)
        drawStars(path, colors)
        drawArc(path, colors)
        drawSun(path, sunAt(now), sheet, colors)
        drawMoon(path, moonAt(now), colors)
        drawLand(path, colors, sunX = placeOf(sunAt(now)).x) { drawClouds(path, colors, now) }
        if (rain > 0f) drawRain(path, fall, rain)
    }
}

@Composable
private fun rememberFall(): State<Float> = rememberInfiniteTransition(label = "rain")
    .animateFloat(0f, 1f, infiniteRepeatable(tween(RAIN_MILLIS, easing = LinearEasing)), label = "fall")

/** The way the sun takes, as a hint that it can be dragged along it. */
private fun DrawScope.drawArc(path: Path, colors: SceneColors) {
    path.rewind()
    (0..ARC_STEPS).forEach { step ->
        val at = placeOf(Place(step / ARC_STEPS.toFloat(), sin(PI.toFloat() * step / ARC_STEPS)))
        if (step == 0) path.moveTo(at.x, at.y) else path.lineTo(at.x, at.y)
    }
    val dash = 5f * density
    val shown = (1f - colors.light.night) * (1f - colors.cloud)
    drawPath(path, Color.White, alpha = 0.4f * shown, style = Stroke(1.5f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))))
}

/** Under a closed sky the sun and the moon wait behind the hills, like the scenery of a paper theatre. */
private fun DrawScope.placeUnder(cloud: Float, place: Place): Offset =
    placeOf(place).let { it.copy(y = lerp(it.y, maxOf(it.y, landY(HIDDEN)), cloud * cloud)) }

private fun DrawScope.placeOf(place: Place): Offset {
    val arc = if (size.height > size.width * TALL) belowNumbers else besideNumbers
    val horizon = landY(HORIZON)
    val height = min(horizon * ARC_HEIGHT, size.width * arc.width * STEEPEST)
    return Offset(size.width * (arc.start + arc.width * place.across), horizon - height * place.altitude)
}

private fun DrawScope.drawSky(path: Path, colors: SceneColors) {
    skyEdges.forEachIndexed { index, edge ->
        val y = landY(edge)
        val cut = landHeight * 0.016f * if (index % 2 == 0) 1f else -1f
        path.rewind()
        path.moveTo(0f, if (index == 0) 0f else y + cut)
        if (index > 0) {
            path.lineTo(size.width * 0.34f, y - cut)
            path.lineTo(size.width * 0.71f, y + cut)
            path.lineTo(size.width, y - cut)
        } else {
            path.lineTo(size.width, 0f)
        }
        path.lineTo(size.width, size.height)
        path.lineTo(0f, size.height)
        path.close()
        drawPath(path, colors.sky(index))
    }
}

/** The sun lies on three discs of paler paper. It turns a little as the day goes by. */
private fun DrawScope.drawSun(path: Path, sun: Place, sheet: SheetColors, colors: SceneColors) {
    if (sun.altitude < -0.4f) return
    val middle = placeUnder(colors.cloud, sun)
    val radius = size.minDimension * 0.1f
    val brightness = 1f - colors.cloud * 0.6f
    listOf(3.2f to 0.09f, 2.35f to 0.13f, 1.6f to 0.2f).forEach { (reach, strength) ->
        drawCircle(Color.White, radius * reach, middle, alpha = strength * brightness)
    }
    rotate(sun.across * 90f, middle) {
        drawFacets(Figures.Sun.facets, sheet.turnedOver(), light = 0f, path, middle - Offset(radius, radius) * 1.15f, radius * 2.3f)
    }
}

/** Six days before it is full: lit on the right, with a sliver missing on the left. */
private fun DrawScope.drawMoon(path: Path, moon: Place, colors: SceneColors) {
    val shown = colors.light.night * (1f - colors.cloud * 0.8f)
    if (shown <= 0f) return
    val middle = placeUnder(colors.cloud, moon)
    val radius = size.minDimension * 0.07f
    drawCircle(colors.moon, radius * 1.7f, middle, alpha = 0.08f * shown)
    drawCircle(colors.moon, radius, middle, alpha = shown)
    path.rewind()
    path.addOval(Rect(middle, radius))
    clipPath(path) { drawCircle(colors.sky(0), radius * 1.1f, middle - Offset(radius * 1.72f, 0f), alpha = 0.8f * shown) }
}

private class Star(val x: Float, val y: Float, val size: Float)

/** Always the same stars, and none behind the numbers. Their height is a share of the sky. */
private val stars: List<Star> = Random(seed = 11).let { random ->
    generateSequence { Star(random.nextFloat(), random.nextFloat() * 0.82f, 1f + random.nextFloat() * 1.6f) }
        .filterNot { it.x < 0.42f && it.y < 0.76f }
        .take(26).toList()
}

private fun DrawScope.drawStars(path: Path, colors: SceneColors) {
    val shown = colors.light.night * (1f - colors.cloud)
    if (shown <= 0f) return
    stars.forEach { star ->
        val half = star.size * density
        val middle = Offset(star.x * size.width, star.y * landY(HORIZON))
        path.rewind()
        path.moveTo(middle.x, middle.y - half)
        path.lineTo(middle.x + half * 0.7f, middle.y)
        path.lineTo(middle.x, middle.y + half)
        path.lineTo(middle.x - half * 0.7f, middle.y)
        path.close()
        drawPath(path, colors.moon, alpha = shown * 0.9f)
    }
}

private class Drop(val x: Float, val phase: Float, val length: Float)

private val drops: List<Drop> = Random(seed = 5).let { random -> List(46) { Drop(random.nextFloat() * 1.2f, random.nextFloat(), 0.05f + random.nextFloat() * 0.05f) } }

/** Rain in thin strips of paper, all falling the same way. */
private fun DrawScope.drawRain(path: Path, fall: Float, amount: Float) {
    val slant = landHeight * 0.16f
    val strip = Size(1.6f * density, 0f)
    drops.forEach { drop ->
        val along = (drop.phase + fall) % 1f
        val top = Offset(drop.x * size.width - slant * along, size.height * (along * 1.15f - 0.1f))
        val length = landHeight * drop.length
        path.rewind()
        path.moveTo(top.x, top.y)
        path.lineTo(top.x + strip.width, top.y)
        path.lineTo(top.x + strip.width - slant * drop.length, top.y + length)
        path.lineTo(top.x - slant * drop.length, top.y + length)
        path.close()
        drawPath(path, Color.White, alpha = 0.42f * amount)
    }
}
