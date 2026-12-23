package com.example.foldableui.feature.weather

import androidx.compose.runtime.Immutable
import com.example.foldableui.day.minutesAt
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

internal val sunrise: LocalTime = LocalTime.of(6, 27)
internal val sunset: LocalTime = LocalTime.of(16, 49)
private val moonrise: LocalTime = LocalTime.of(13, 50)
private const val MOON_IS_UP = 710f

/** How far below the horizon the sun is once the sky is quite dark. */
private const val NIGHTFALL = 0.45f

/** How close to the horizon the sun has to be to colour the sky. */
private const val GLOW_REACH = 0.2f

/** Where the sun or the moon stands: [across] from rising (0) to setting (1), and how high. Negative is down. */
@Immutable
internal data class Place(val across: Float, val altitude: Float)

/** [night] is 0 by day and 1 in the dark; [glow] is 1 while the sun is on the horizon. */
@Immutable
internal data class SkyLight(val night: Float, val glow: Float)

internal fun sunAt(minute: Float): Place {
    val rise = minutesAt(sunrise)
    return placeAt((minute - rise) / (minutesAt(sunset) - rise))
}

internal fun moonAt(minute: Float): Place = placeAt((minute - minutesAt(moonrise)) / MOON_IS_UP)

internal fun lightAt(minute: Float): SkyLight {
    val altitude = sunAt(minute).altitude
    val dark = (-altitude / NIGHTFALL).coerceIn(0f, 1f)
    val nearness = altitude / GLOW_REACH
    return SkyLight(night = dark * dark * (3 - 2 * dark), glow = exp(-nearness * nearness))
}

private fun placeAt(across: Float) = Place(across, sin(PI.toFloat() * across))
