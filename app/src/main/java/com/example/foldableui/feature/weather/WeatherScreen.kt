package com.example.foldableui.feature.weather

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.example.foldableui.app.StatusBarOver
import com.example.foldableui.day.clock
import com.example.foldableui.day.long
import com.example.foldableui.day.timeAt
import com.example.foldableui.ui.components.PagePanel
import com.example.foldableui.ui.components.RollingText
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.LocalPage
import com.example.foldableui.ui.fold.Page
import com.example.foldableui.ui.fold.PageMargin
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.fold.WideColumns
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.motion.Replacing
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.theme.Orime

/** How much of a phone the sky takes up. The rest scrolls beneath it, so the sun can be watched while it moves. */
private const val SKY_SHARE = 0.43f

/** A window onto Kyoto, and the hours and days that change what can be seen through it. */
@Composable
fun WeatherScreen(weather: WeatherState) {
    val spread = LocalFold.current.spread
    // The sky is always dark enough at the top for white icons, whatever the hour.
    StatusBarOver(if (spread is Spread.Facing) null else Orime.sheet.front)
    when (spread) {
        Spread.Single -> Column(Modifier.fillMaxSize()) {
            SkyPage(weather, Modifier.weight(SKY_SHARE))
            Box(Modifier.weight(1f - SKY_SHARE)) {
                CompositionLocalProvider(LocalPage provides LocalPage.current.copy(top = 0.dp)) { ForecastPage(weather) }
            }
        }

        is Spread.Facing -> FoldPages(
            first = { PagePanel(Modifier) { SkyPage(weather) } },
            second = { ForecastPage(weather) },
        )

        is Spread.Stacked -> FoldPages(
            first = { SkyPage(weather) },
            second = { if (hasWidePages) WideForecastPage(weather) else ForecastPage(weather) },
        )
    }
}

/** The picture with the weather written on its sky. Dragging across it takes the sun along. */
@Composable
private fun SkyPage(weather: WeatherState, modifier: Modifier = Modifier) {
    val page = LocalPage.current
    val sky = weather.forecast.sky
    val time = timeAt(weather.minute.toInt()).clock()
    Box(
        modifier
            .fillMaxSize()
            .pointerInput(weather) {
                detectHorizontalDragGestures { change, across ->
                    change.consume()
                    weather.share += across / size.width
                }
            }
            .clearAndSetSemantics { contentDescription = "${sky.label} over Kyoto at $time, ${weather.temperature} degrees" },
    ) {
        Landscape(weather, Modifier.fillMaxSize())
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Column(Modifier.padding(start = page.start + PageMargin, top = page.top + 14.dp).unfoldIn(2)) {
                RollingText("${weather.temperature}°", Orime.type.hero)
                Replacing(sky.label) { Text(it, style = Orime.type.heading) }
                Row {
                    Text("${weather.forecast.date.long().substringBefore(' ')}, ", style = Orime.type.label)
                    RollingText(time, Orime.type.label)
                }
            }
        }
    }
}

@Composable
private fun ForecastPage(weather: WeatherState) {
    Page {
        HourChart(weather, Modifier.unfoldIn(3))
        Note(weather, Modifier.unfoldIn(4))
        WeekAhead(weather, Modifier.unfoldIn(5))
    }
}

@Composable
private fun WideForecastPage(weather: WeatherState) = WideColumns(
    first = {
        Page {
            HourChart(weather, Modifier.unfoldIn(3))
            Note(weather, Modifier.unfoldIn(4))
        }
    },
    second = { Page { WeekAhead(weather, Modifier.unfoldIn(4)) } },
)
