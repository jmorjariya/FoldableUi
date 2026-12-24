package com.example.foldableui.feature.weather

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.drawFacets
import com.example.foldableui.ui.theme.Orime

/** A cloud resting at ([x], [y]), as shares of the picture's width and of its sky. It comes in from the side it is nearer to. */
private class Cloud(
    val x: Float,
    val y: Float,
    val width: Float,
    val drift: Float,
    val comesAt: Float
)

private val clouds = listOf(
    Cloud(x = 0.74f, y = 0.64f, width = 0.36f, drift = 0.05f, comesAt = 0f),
    Cloud(x = 0.98f, y = 0.46f, width = 0.42f, drift = 0.08f, comesAt = 0.05f),
    Cloud(x = 0.20f, y = 0.93f, width = 0.40f, drift = 0.06f, comesAt = 0.55f),
    Cloud(x = 0.52f, y = 0.88f, width = 0.34f, drift = 0.04f, comesAt = 0.6f),
)

/** By how much the sky has to fill up for a cloud to come all the way in. */
private const val ARRIVAL = 0.4f
private const val MINUTES_IN_DAY = 1440f

/** Clouds slide in as the sky fills up, and drift a little with the hours. */
internal fun DrawScope.drawClouds(path: Path, colors: SceneColors, minute: Float) {
    val paper = colors.clouds()
    clouds.forEach { cloud ->
        val arrived = ((colors.cloud - cloud.comesAt) / ARRIVAL).coerceIn(0f, 1f)
        if (arrived <= 0f) return@forEach
        val side = if (cloud.x < 0.5f) -1f else 1f
        val x =
            cloud.x + side * (1f - arrived) * 0.9f + cloud.drift * (minute / MINUTES_IN_DAY - 0.5f)
        val width = size.width * cloud.width
        drawCloud(path, Offset(size.width * x, landY(HORIZON) * cloud.y), width, paper)
    }
}

/** Three rounds on a flat foot, with a thin shadow under the cut edge. */
private fun DrawScope.drawCloud(path: Path, middle: Offset, width: Float, color: Color) {
    val height = width * 0.42f
    val foot = middle.y + height / 2
    path.rewind()
    path.addRoundRect(
        RoundRect(
            Rect(
                Offset(middle.x - width / 2, foot - height * 0.46f),
                Size(width, height * 0.46f)
            ), CornerRadius(height * 0.23f)
        )
    )
    path.addOval(Rect(Offset(middle.x - width * 0.16f, foot - height * 0.42f), height * 0.34f))
    path.addOval(Rect(Offset(middle.x + width * 0.1f, foot - height * 0.55f), height * 0.45f))
    path.addOval(Rect(Offset(middle.x + width * 0.3f, foot - height * 0.34f), height * 0.26f))
    translate(top = height * 0.07f) { drawPath(path, Color.Black, alpha = 0.12f) }
    drawPath(path, color)
}

/** The sky of a whole day as a small picture. */
@Composable
internal fun SkyMark(sky: Sky, modifier: Modifier = Modifier) {
    val sheet = Orime.sheet
    val path = remember { Path() }
    val cloud = lerp(sheet.mark, sheet.raised, 0.35f)
    Canvas(modifier) {
        if (sky.cloud < 1f) {
            val side = size.minDimension * if (sky == Sky.Clear) 1f else 0.72f
            val corner = if (sky == Sky.Clear) Offset.Zero else Offset(size.width - side, 0f)
            drawFacets(Figures.Sun.facets, sheet.turnedOver(), light = 0f, path, corner, side)
        }
        if (sky.cloud > 0f) drawCloud(
            path,
            Offset(center.x, size.height * if (sky.rain > 0f) 0.42f else 0.58f),
            size.width * 0.92f,
            cloud
        )
        if (sky.rain > 0f) {
            listOf(0.3f, 0.52f, 0.74f).forEach { x ->
                drawLine(
                    sheet.mark,
                    Offset(size.width * x, size.height * 0.72f),
                    Offset(size.width * (x - 0.07f), size.height * 0.96f),
                    size.width * 0.07f
                )
            }
        }
    }
}
