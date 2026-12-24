package com.example.foldableui.feature.move

import androidx.compose.runtime.Immutable
import androidx.compose.ui.util.lerp
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.roundToLong

/** What was noted down along the way: kilometres from the gate, metres above the sea, minutes since setting out. */
@Immutable
internal data class Reading(val kilometres: Float, val height: Float, val minutes: Float)

/** A place on the trail that has a name, at a [share] of its length. */
@Immutable
internal data class Stop(val name: String, val share: Float)

/** Where the walk was at one moment. */
@Immutable
internal data class Place(val kilometres: Float, val height: Float, val time: LocalTime)

/** A walk that is over, to be looked through from one end to the other. */
@Immutable
internal class Climb(
    private val start: LocalTime,
    val readings: List<Reading>,
    stops: List<Pair<String, Float>>
) {

    /** In kilometres. */
    val length: Float = readings.last().kilometres
    val stops: List<Stop> = stops.map { (name, kilometres) -> Stop(name, kilometres / length) }
    val summit: Stop = stopAt(readings.maxBy { it.height }.kilometres / length)

    fun at(share: Float): Place {
        val distance = share.coerceIn(0f, 1f) * length
        val next = readings.indexOfFirst { it.kilometres >= distance }.coerceAtLeast(1)
        val from = readings[next - 1]
        val to = readings[next]
        val between = (distance - from.kilometres) / (to.kilometres - from.kilometres)
        val minutes = lerp(from.minutes, to.minutes, between).roundToLong()
        return Place(distance, lerp(from.height, to.height, between), start.plusMinutes(minutes))
    }

    fun stopAt(share: Float): Stop = stops.minBy { abs(it.share - share) }
}

/** Up Inari-yama and back this morning. Distances and heights are roughly the real ones, the times are made up. */
internal val climb = Climb(
    start = LocalTime.of(7, 8),
    readings = listOf(
        Reading(0f, 36f, 0f),
        Reading(0.15f, 40f, 3f),
        Reading(0.3f, 46f, 7f),
        Reading(0.45f, 58f, 11f),
        Reading(0.6f, 66f, 15f),
        Reading(0.8f, 78f, 20f),
        Reading(0.95f, 92f, 25f),
        Reading(1.1f, 97f, 29f),
        Reading(1.22f, 110f, 33f),
        Reading(1.35f, 127f, 38f),
        Reading(1.5f, 142f, 43f),
        Reading(1.7f, 164f, 50f),
        Reading(1.9f, 172f, 57f),
        Reading(2.1f, 186f, 63f),
        Reading(2.3f, 208f, 70f),
        Reading(2.5f, 233f, 77f),
        Reading(2.65f, 221f, 82f),
        Reading(2.85f, 205f, 86f),
        Reading(3.1f, 166f, 92f),
        Reading(3.3f, 140f, 96f),
        Reading(3.55f, 112f, 100f),
        Reading(3.8f, 74f, 105f),
        Reading(4f, 52f, 109f),
        Reading(4.2f, 36f, 112f),
    ),
    stops = listOf(
        "Gate" to 0f,
        "Thousand gates" to 0.3f,
        "Inner shrine" to 0.6f,
        "Shin-ike pond" to 1.1f,
        "Crossroads" to 1.7f,
        "Summit" to 2.5f,
        "Way down" to 3.55f,
    ),
)
