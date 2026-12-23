package com.example.foldableui.feature.weather

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.util.lerp
import com.example.foldableui.day.Day
import com.example.foldableui.day.minutesAt
import kotlin.math.roundToInt

private const val MINUTES_IN_HOUR = 60f
private val FIRST_MINUTE = HOURS_SHOWN.first * MINUTES_IN_HOUR
private val LAST_MINUTE = HOURS_SHOWN.last * MINUTES_IN_HOUR

/** The day and the moment being looked at, and the weather then. */
@Stable
class WeatherState {

    var day by mutableIntStateOf(0)
    var minute by mutableFloatStateOf(minutesAt(Day.now).toFloat())
        private set

    val forecast: DayForecast get() = weekAhead[day]
    val temperature: Int get() = temperatureAt(minute)

    /** The same moment as a share of the hours shown. */
    var share: Float
        get() = (minute - FIRST_MINUTE) / (LAST_MINUTE - FIRST_MINUTE)
        set(value) {
            minute = lerp(FIRST_MINUTE, LAST_MINUTE, value.coerceIn(0f, 1f))
        }

    /** How warm it is at this moment, whichever moment is being looked at. */
    val now: Int = weekAhead.first().temperatureAt(minutesAt(Day.now).toFloat())

    fun temperatureAt(minute: Float): Int = forecast.temperatureAt(minute)
}

private fun DayForecast.temperatureAt(minute: Float): Int {
    val hour = (minute - FIRST_MINUTE) / MINUTES_IN_HOUR
    val before = hour.toInt().coerceIn(warmthByHour.indices)
    val after = (before + 1).coerceAtMost(warmthByHour.lastIndex)
    val warmth = lerp(warmthByHour[before], warmthByHour[after], hour - before)
    return lerp(low.toFloat(), high.toFloat(), warmth).roundToInt()
}
