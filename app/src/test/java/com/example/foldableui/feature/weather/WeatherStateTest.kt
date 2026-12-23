package com.example.foldableui.feature.weather

import com.example.foldableui.day.Day
import com.example.foldableui.day.minutesAt
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherStateTest {

    private val weather = WeatherState()

    private fun at(hour: Int, minute: Int = 0) = minutesAt(LocalTime.of(hour, minute)).toFloat()

    @Test
    fun `it opens on the present moment, with the temperature Today shows`() {
        assertEquals(at(13, 20), weather.minute)
        assertEquals(15, weather.temperature)
        assertEquals(Day.date, weather.forecast.date)
    }

    @Test
    fun `the sun is on the horizon when it rises and sets, and highest in between`() {
        val (sunrise, noon, sunset) = listOf(at(6, 27), at(11, 38), at(16, 49)).map(::sunAt)

        assertEquals(0f, sunrise.altitude, 0.001f)
        assertEquals(1f, noon.altitude, 0.001f)
        assertEquals(0f, sunset.altitude, 0.001f)
        assertTrue(sunrise.across < noon.across && noon.across < sunset.across)
        assertTrue(sunAt(at(19)).altitude < 0f)
    }

    @Test
    fun `it is light at noon, dark in the evening and glows in between`() {
        val noon = lightAt(at(12))
        val dusk = lightAt(at(16, 49))
        val evening = lightAt(at(21))

        assertEquals(0f, noon.night, 0.01f)
        assertEquals(1f, evening.night, 0.01f)
        assertTrue(dusk.glow > 0.9f && noon.glow < 0.1f && evening.glow < 0.1f)
    }

    @Test
    fun `every day reaches its high and its low`() {
        weekAhead.indices.forEach { day ->
            weather.day = day
            val temperatures = HOURS_SHOWN.map { weather.temperatureAt(it * 60f) }

            assertEquals(weekAhead[day].high, temperatures.max())
            assertEquals(weekAhead[day].low, temperatures.min())
        }
    }

    @Test
    fun `the temperature changes gradually from one hour to the next`() {
        assertEquals(listOf(11, 12, 13), listOf(at(10), at(10, 30), at(11)).map(weather::temperatureAt))
    }

    @Test
    fun `the present temperature stays the same while another moment is looked at`() {
        weather.day = 3
        weather.share = 1f

        assertEquals(15, weather.now)
    }

    @Test
    fun `the time cannot be dragged out of the day`() {
        weather.share = 1.4f
        assertEquals(at(22), weather.minute)

        weather.share = -0.2f
        assertEquals(at(6), weather.minute)

        weather.share = 0.5f
        assertEquals(at(14), weather.minute)
    }

    @Test
    fun `a note never promises a temperature the chart does not show`() {
        weekAhead.indices.forEach { day ->
            weather.day = day
            val promised = Regex("(\\d+)° .* at (\\d+):00").find(weather.forecast.note) ?: return@forEach
            val (degrees, hour) = promised.destructured
            assertEquals("day $day", weather.temperatureAt(hour.toInt() * 60f), degrees.toInt())
        }
    }

    @Test
    fun `only today's note speaks of tonight's visit`() {
        assertEquals(listOf(0), weekAhead.indices.filter { "Kiyomizu" in weekAhead[it].note })
    }
}
