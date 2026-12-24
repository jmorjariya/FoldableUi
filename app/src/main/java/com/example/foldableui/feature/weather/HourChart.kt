package com.example.foldableui.feature.weather

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.foldableui.day.clock
import com.example.foldableui.day.timeAt
import com.example.foldableui.ui.components.CapFontScale
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.TitleLine
import com.example.foldableui.ui.components.slideAlong
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SheetColors

private val ChartHeight = 128.dp
private const val HOURS_BETWEEN_LABELS = 4
private val LabelGap = 6.dp
private const val MAX_LABEL_SCALE = 1.5f

/** Room over the warmest hour for the number at the marker, and under the coldest so that it is never flat. */
private const val HEADROOM = 0.24f
private const val FOOTROOM = 0.2f

/** The scale runs from the coldest to the warmest hour of the whole week, so days can be compared. */
private val coldest = weekAhead.minOf { it.low }.toFloat()
private val warmest = weekAhead.maxOf { it.high }.toFloat()

/** The temperature through the day, folded like a ridge. Sliding along it moves the time. */
@Composable
internal fun HourChart(weather: WeatherState, modifier: Modifier = Modifier) {
    val sheet = Orime.sheet
    val haptics = LocalHapticFeedback.current
    val forecast = weather.forecast
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        TitleLine(
            "Hour by hour",
            "High ${forecast.high}°, low ${forecast.low}°",
            Orime.type.title,
            detailColor = sheet.onGroundSoft
        )
        val time = timeAt(weather.minute.toInt()).clock()
        Ridge(
            weather,
            Modifier.slideAlong(
                weather.share,
                "Time of day",
                "$time, ${weather.temperature} degrees"
            ) { share ->
                val hour = weather.minute.toInt() / 60
                weather.share = share
                if (weather.minute.toInt() / 60 != hour) haptics.performHapticFeedback(
                    HapticFeedbackType.SegmentFrequentTick
                )
            },
        )
        CapFontScale(MAX_LABEL_SCALE) { HourLabels() }
    }
}

/** Every label is centred under its hour, except at both ends, where it has to stay on the page. None reaches into the next. */
@Composable
private fun HourLabels() {
    val ink = Orime.sheet.onGroundSoft
    Layout(
        content = {
            HOURS_SHOWN.step(HOURS_BETWEEN_LABELS)
                .forEach { FittingText("$it:00", Orime.type.small, color = ink, maxLines = 1) }
        },
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {},
    ) { texts, constraints ->
        // The last label moves in by half its width, towards the one before it.
        val widest = (constraints.maxWidth / texts.lastIndex - LabelGap.roundToPx()) * 2 / 3
        val labels = texts.map { it.measure(Constraints(maxWidth = widest)) }
        layout(constraints.maxWidth, labels.maxOf { it.height }) {
            labels.forEachIndexed { index, label ->
                val middle = constraints.maxWidth * index / labels.lastIndex
                label.place(
                    (middle - label.width / 2).coerceIn(
                        0,
                        constraints.maxWidth - label.width
                    ), 0
                )
            }
        }
    }
}

@Composable
private fun Ridge(weather: WeatherState, modifier: Modifier) {
    val sheet = Orime.sheet
    val measurer = rememberTextMeasurer()
    val entrance = LocalEntrance.current
    // Every hour lies between the high and the low, so animating those two bends the whole ridge.
    val high by animateFloatAsState(
        weather.forecast.high.toFloat(),
        Motion.settle(),
        label = "high"
    )
    val low by animateFloatAsState(weather.forecast.low.toFloat(), Motion.settle(), label = "low")
    val share by animateFloatAsState(weather.share, Motion.crisp(), label = "share")
    val number = measurer.measure("${weather.temperature}°", Orime.type.heading)
    val path = remember { Path() }
    Canvas(modifier
        .fillMaxWidth()
        .height(ChartHeight)) {
        val rise = Motion.Unfold.transform(entrance())
        val points = warmthByHour.mapIndexed { index, warmth ->
            val scaled = (lerp(low, high, warmth) - coldest) / (warmest - coldest)
            val height = size.height * (FOOTROOM + (1f - HEADROOM - FOOTROOM) * scaled) * rise
            Offset(size.width * index / warmthByHour.lastIndex, size.height - height)
        }
        val x = size.width * share
        clipRect(right = x) { drawFolds(path, points, sheet.mark) }
        clipRect(left = x) { drawFolds(path, points, lerp(sheet.mark, sheet.ground, 0.7f)) }
        drawMarker(Offset(x, points.heightAt(share)), number, sheet)
    }
}

/** One panel for each hour, facing one way and then the other. */
private fun DrawScope.drawFolds(path: Path, points: List<Offset>, color: Color) {
    points.zipWithNext().forEachIndexed { index, (from, to) ->
        path.rewind()
        path.moveTo(from.x, from.y)
        path.lineTo(to.x + 0.6f, to.y)
        path.lineTo(to.x + 0.6f, size.height)
        path.lineTo(from.x, size.height)
        path.close()
        drawPath(
            path,
            if (index % 2 == 0) lerp(color, Color.White, 0.14f) else lerp(color, Color.Black, 0.07f)
        )
    }
}

private fun List<Offset>.heightAt(share: Float): Float {
    val at = share.coerceIn(0f, 1f) * lastIndex
    val before = at.toInt().coerceAtMost(lastIndex - 1)
    return lerp(this[before].y, this[before + 1].y, at - before)
}

private fun DrawScope.drawMarker(top: Offset, number: TextLayoutResult, sheet: SheetColors) {
    val radius = 6.dp.toPx()
    drawLine(sheet.onGround, top, Offset(top.x, size.height), 2.dp.toPx())
    drawCircle(sheet.ground, radius + 2.dp.toPx(), top)
    drawCircle(sheet.onGround, radius, top)
    val left = (top.x - number.size.width / 2f).coerceIn(0f, size.width - number.size.width)
    drawText(
        number,
        sheet.onGround,
        Offset(left, top.y - radius - 4.dp.toPx() - number.size.height)
    )
}
