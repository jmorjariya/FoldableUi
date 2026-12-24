package com.example.foldableui.feature.weather

import androidx.compose.runtime.Immutable
import com.example.foldableui.day.Day
import java.time.LocalDate

/** What the sky is doing: how much of it is [cloud], and whether there is [rain] in it. */
enum class Sky(val label: String, val cloud: Float, val rain: Float, val note: String) {
    Clear("Clear", 0f, 0f, "Blue from morning to evening, and cold as soon as the sun is down."),
    Broken("Some cloud", 0.45f, 0f, "A few clouds before noon, then sun. No umbrella needed."),
    Cloudy("Cloudy", 1f, 0f, "Soft light all day, which suits the maples in photographs."),
    Rain("Rain", 1f, 1f, "Take the umbrella by the door. The moss gardens are best in the rain."),
}

/** [humidity] in percent, [wind] in metres per second. */
@Immutable
data class DayForecast(
    val date: LocalDate,
    val high: Int,
    val low: Int,
    val sky: Sky,
    val humidity: Int,
    val wind: Int,
    val note: String = sky.note,
)

internal val weekAhead: List<DayForecast> = listOf(
    forecast(
        0,
        16,
        6,
        Sky.Clear,
        humidity = 52,
        wind = 2
    ).copy(note = "It will be 10° when Kiyomizu closes at 19:00. Take the thick scarf."),
    forecast(1, 17, 7, Sky.Clear, humidity = 49, wind = 2),
    forecast(2, 14, 8, Sky.Cloudy, humidity = 63, wind = 3),
    forecast(3, 12, 9, Sky.Rain, humidity = 86, wind = 5),
    forecast(4, 13, 6, Sky.Broken, humidity = 61, wind = 4),
    forecast(5, 14, 5, Sky.Clear, humidity = 50, wind = 2),
    forecast(6, 15, 5, Sky.Clear, humidity = 48, wind = 1),
)

private fun forecast(daysAhead: Long, high: Int, low: Int, sky: Sky, humidity: Int, wind: Int) =
    DayForecast(Day.date.plusDays(daysAhead), high, low, sky, humidity, wind)

internal val HOURS_SHOWN = 6..22

/** How warm each of [HOURS_SHOWN] is, from the low (0) to the high (1) of its day. */
internal val warmthByHour = listOf(
    0f,
    0f,
    0.1f,
    0.3f,
    0.5f,
    0.7f,
    0.8f,
    0.9f,
    1f,
    0.9f,
    0.8f,
    0.6f,
    0.5f,
    0.4f,
    0.3f,
    0.2f,
    0.2f
)
