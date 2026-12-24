package com.example.foldableui.feature.weather

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.day.Day
import com.example.foldableui.day.clock
import com.example.foldableui.day.long
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.PaperCard
import com.example.foldableui.ui.components.RoomFor
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.Replacing
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime

private val coldest = weekAhead.minOf { it.low }
private val warmest = weekAhead.maxOf { it.high }
private val temperatures = weekAhead.flatMap { listOf(it.low, it.high) }.distinct().map { "$it°" }
private val DayForecast.shortName: String
    get() = if (date == Day.date) "Today" else date.long().take(3)

/** Seven days, each as a bar from its low to its high on one scale. Tapping one brings its weather. */
@Composable
internal fun WeekAhead(weather: WeatherState, modifier: Modifier = Modifier) {
    Column(modifier
        .fillMaxWidth()
        .selectableGroup()) {
        FittingText("The week", Orime.type.title, Modifier.padding(bottom = 6.dp))
        weekAhead.forEachIndexed { index, forecast ->
            DayRow(forecast, isChosen = index == weather.day) { weather.day = index }
        }
    }
}

@Composable
private fun DayRow(forecast: DayForecast, isChosen: Boolean, onChoose: () -> Unit) {
    val sheet = Orime.sheet
    val paper by animateColorAsState(
        if (isChosen) sheet.raised else sheet.raised.copy(alpha = 0f),
        Motion.settle(),
        label = "row"
    )
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(isChosen, onClick = onChoose)
            .semantics {
                contentDescription =
                    with(forecast) { "${date.long()}, ${sky.label.lowercase()}, $low to $high degrees" }
            }
            .clip(ControlShape)
            .background(paper)
            .heightIn(min = 50.dp)
            .padding(horizontal = 12.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        RoomFor(weekAhead.map { it.shortName }, Orime.type.heading) {
            Text(
                forecast.shortName,
                style = Orime.type.heading
            )
        }
        SkyMark(forecast.sky, Modifier.size(28.dp))
        Temperature(forecast.low, sheet.onGroundSoft, TextAlign.End)
        Range(forecast, sheet.line, sheet.mark, Modifier.weight(1f))
        Temperature(forecast.high, sheet.onGround, TextAlign.Start)
    }
}

@Composable
private fun Temperature(degrees: Int, color: Color, align: TextAlign) {
    RoomFor(temperatures, Orime.type.label) {
        Text(
            "$degrees°",
            Modifier.matchParentSize(),
            color,
            style = Orime.type.label,
            textAlign = align
        )
    }
}

@Composable
private fun Range(forecast: DayForecast, track: Color, color: Color, modifier: Modifier) {
    Canvas(modifier.height(8.dp)) {
        fun x(temperature: Int) = size.width * (temperature - coldest) / (warmest - coldest)
        val round = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = round)
        val from = x(forecast.low)
        drawRoundRect(color, Offset(from, 0f), Size(x(forecast.high) - from, size.height), round)
    }
}

/** Something to do about the weather, and three numbers for those who want them. */
@Composable
internal fun Note(weather: WeatherState, modifier: Modifier = Modifier) {
    val forecast = weather.forecast
    PaperCard(modifier.fillMaxWidth()) {
        RoomFor(weekAhead.map { it.note }, Orime.type.body, Modifier.fillMaxWidth()) {
            Replacing(forecast.note) { Text(it, style = Orime.type.body) }
        }
        Row(Modifier
            .fillMaxWidth()
            .padding(top = 14.dp), Arrangement.spacedBy(12.dp)) {
            Fact(R.drawable.ic_wb_twilight, sunset.clock(), "sunset", Modifier.weight(1f))
            Fact(R.drawable.ic_air, "${forecast.wind} m/s", "wind", Modifier.weight(1f))
            Fact(R.drawable.ic_water_drop, "${forecast.humidity}%", "humidity", Modifier.weight(1f))
        }
    }
}

@Composable
private fun Fact(icon: Int, value: String, name: String, modifier: Modifier) {
    Column(modifier) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            Modifier.size(22.dp),
            tint = Orime.sheet.mark
        )
        FittingText(value, Orime.type.heading, Modifier.padding(top = 4.dp))
        FittingText(name, Orime.type.small, color = Orime.sheet.onGroundSoft, maxLines = 1)
    }
}
