package com.example.foldableui.feature.atlas

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import com.example.foldableui.R
import com.example.foldableui.day.Day
import com.example.foldableui.day.Event
import com.example.foldableui.day.tripPlan
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.PaperFigure
import com.example.foldableui.ui.theme.Sheet
import java.time.LocalTime

internal enum class Way(val label: String, @param:DrawableRes val icon: Int) {
    Walk("on foot", R.drawable.ic_directions_walk),
    Train("by train", R.drawable.ic_train),
    Bus("by bus", R.drawable.ic_directions_bus),
}

/** Somewhere to be today. Only the house, where the day begins, has no [event] to go with it. */
@Immutable
internal class Stop(val place: String, val event: Event?) {
    val at: Offset = whereabouts.getValue(place)
    val title: String = event?.title ?: place
    val figure: PaperFigure = event?.kind?.figure ?: Figures.House
    val sheet: Sheet = event?.kind?.sheet ?: Sheet.Marigold
}

/** The way from one stop to the next, along the streets and lines in [path]. */
@Immutable
internal class Leg(val way: Way, val minutes: Int, val arrive: LocalTime, val path: List<Offset>) {

    private val pieces: List<Float> = path.zipWithNext { from, to -> (to - from).getDistance() }
    val length: Float = pieces.sum()
    val leave: LocalTime = arrive.minusMinutes(minutes.toLong())

    fun pointAt(share: Float): Offset {
        val distance = share.coerceIn(0f, 1f) * length
        val starts = pieces.runningFold(0f, Float::plus)
        val piece = pieces.indices.last { it == 0 || starts[it] <= distance }
        return lerp(
            path[piece],
            path[piece + 1],
            ((distance - starts[piece]) / pieces[piece]).coerceAtMost(1f)
        )
    }

    /** The part of the way between two shares of its length. */
    fun between(from: Float, to: Float): List<Offset> {
        if (from >= to) return emptyList()
        val corners = pieces.runningFold(0f, Float::plus).zip(path)
            .filter { (distance, _) -> distance > from * length && distance < to * length }
            .map { (_, corner) -> corner }
        return listOf(pointAt(from)) + corners + pointAt(to)
    }
}

/** Where to go today. A position on it is counted in legs: 0 is the first stop, 1.5 is halfway from the second to the third. */
@Immutable
internal class Route(val stops: List<Stop>, val legs: List<Leg>) {

    val length: Float = legs.map { it.length }.sum()

    fun pointAt(position: Float): Offset {
        val leg = position.toInt().coerceIn(legs.indices)
        return legs[leg].pointAt(position - leg)
    }

    fun between(from: Float, to: Float): List<Offset> = legs.flatMapIndexed { index, leg ->
        leg.between((from - index).coerceIn(0f, 1f), (to - index).coerceIn(0f, 1f))
    }
}

/** How to get to each of today's events, in their order, with the corners on the way there. */
private val ways: List<Triple<Way, Int, List<Offset>>> = listOf(
    Triple(
        Way.Train, 38,
        listOf(
            kyoto(35.0300, 135.7595),
            kyoto(34.9858, 135.7595),
            kyoto(34.9812, 135.7690),
            kyoto(34.9700, 135.7712)
        ),
    ),
    Triple(
        Way.Train, 26,
        listOf(
            kyoto(34.9690, 135.7693),
            kyoto(34.9815, 135.7700),
            kyoto(34.9893, 135.7686),
            kyoto(34.9957, 135.7690),
            kyoto(35.0038, 135.7690),
            kyoto(35.0038, 135.7649)
        ),
    ),
    Triple(
        Way.Walk, 30,
        listOf(
            kyoto(35.0050, 135.7690),
            kyoto(35.0090, 135.7690),
            kyoto(35.0090, 135.7780),
            kyoto(35.0130, 135.7780)
        ),
    ),
    Triple(
        Way.Walk, 32,
        listOf(
            kyoto(35.0090, 135.7828),
            kyoto(35.0050, 135.7815),
            kyoto(35.0000, 135.7812),
            kyoto(34.9965, 135.7806)
        ),
    ),
    Triple(
        Way.Bus, 38,
        listOf(kyoto(34.9957, 135.7780), kyoto(35.0170, 135.7780), kyoto(35.0300, 135.7780)),
    ),
)

internal val todaysRoute: Route = run {
    val events = tripPlan.filter { it.date == Day.date }.sortedBy { it.start }
    val stops = listOf(Stop("Machiya", event = null)) + events.map { Stop(it.place, it) }
    val legs = ways.mapIndexed { index, (way, minutes, corners) ->
        Leg(
            way,
            minutes,
            events[index].start,
            listOf(stops[index].at) + corners + stops[index + 1].at
        )
    }
    Route(stops, legs)
}
