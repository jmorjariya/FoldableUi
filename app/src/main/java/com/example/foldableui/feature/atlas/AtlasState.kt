package com.example.foldableui.feature.atlas

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.example.foldableui.day.Day
import com.example.foldableui.day.clock
import com.example.foldableui.day.waitingTime
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Never shows less of the city than this, in kilometres. */
private const val CLOSEST = 1.3f

/** What the camera keeps in the picture. */
internal enum class Aim { Boat, WholeDay, Anywhere }

/** Which stop is chosen, how far the paper boat has come on its way there, and what the map shows. */
@Stable
class AtlasState {

    internal val route = todaysRoute
    private val next = route.stops.indexOfFirst { it.event != null && it.event.start > Day.now }

    var chosen by mutableIntStateOf(next)
        private set

    /** The boat goes from stop to stop by itself. */
    var isTouring by mutableStateOf(false)

    /** Where the boat is on the route. It starts one stop back, and sails up when the map opens. */
    var boat by mutableFloatStateOf(next - 1f)

    /** False until the boat has left for the first time. */
    internal var hasSailed = false

    /** The part of the screen that shows the map. */
    internal var port by mutableStateOf(
        Viewport(
            Size(1f, 1f),
            clear = Rect(0f, 0f, 1f, 1f),
            zoom = 1f..1f
        )
    )

    /** How much of the way from [departure] to its new aim the camera has covered. */
    var arrival by mutableFloatStateOf(1f)

    /** Counts how often the camera was sent somewhere, for the animation that takes it there. */
    internal var turns by mutableIntStateOf(0)
        private set
    private var departure by mutableStateOf(Camera(Offset.Zero, scale = 1f))
    private var anywhere by mutableStateOf(departure)
    internal var aim by mutableStateOf(Aim.Boat)
        private set

    internal val stop: Stop get() = route.stops[chosen]

    internal val camera: Camera
        get() {
            val target = when (aim) {
                Aim.Boat -> framing(
                    areaAround(
                        route.between(
                            boat - 1f,
                            boat
                        ) + route.pointAt(boat)
                    ), port
                )

                Aim.WholeDay -> framing(areaAround(route.legs.flatMap { it.path }), port)
                Aim.Anywhere -> anywhere
            }
            return if (arrival >= 1f) target else between(departure, target, arrival)
        }

    fun choose(stop: Int) {
        isTouring = false
        sailTo(stop)
    }

    fun sailTo(stop: Int) {
        if (aim != Aim.Boat) turnTo(Aim.Boat)
        chosen = stop
    }

    fun showWholeDay() {
        isTouring = false
        turnTo(Aim.WholeDay)
    }

    /** From a button or a double tap, so the camera travels there. */
    fun zoom(by: Float, focus: Offset = port.clear.center) {
        isTouring = false
        val closer = camera.zoomed(by, focus, port)
        turnTo(Aim.Anywhere)
        anywhere = closer
    }

    /** Under a finger, so the camera is there at once. */
    fun move(by: Offset, zoom: Float, focus: Offset) {
        isTouring = false
        anywhere = camera.zoomed(zoom, focus, port).panned(by, port)
        aim = Aim.Anywhere
        arrival = 1f
    }

    internal fun headline(stop: Int): String {
        val leg = route.legs.getOrNull(stop - 1)
            ?: return "Set out at ${route.legs.first().leave.clock()}"
        return when {
            leg.arrive <= Day.now -> "Arrived at ${leg.arrive.clock()}"
            stop == next -> "Leave ${
                waitingTime(
                    Day.now.until(leg.leave, ChronoUnit.MINUTES).toInt()
                ).lowercase()
            }"

            else -> "Leave by ${leg.leave.clock()}"
        }
    }

    internal fun detail(stop: Int): String {
        val leg = route.legs.getOrNull(stop - 1)
            ?: return "${route.length.kilometres()} through the city today"
        return "${leg.minutes} minutes ${leg.way.label}, ${leg.length.kilometres()}"
    }

    private fun turnTo(aim: Aim) {
        departure = camera
        arrival = 0f
        turns++
        this.aim = aim
    }
}

private fun Float.kilometres(): String = "%.1f km".format(Locale.UK, this)

private fun areaAround(places: List<Offset>): Rect {
    val area = Rect(
        places.minOf { it.x },
        places.minOf { it.y },
        places.maxOf { it.x },
        places.maxOf { it.y })
    return Rect(
        left = area.left - ((CLOSEST - area.width) / 2).coerceAtLeast(0f),
        top = area.top - ((CLOSEST - area.height) / 2).coerceAtLeast(0f),
        right = area.right + ((CLOSEST - area.width) / 2).coerceAtLeast(0f),
        bottom = area.bottom + ((CLOSEST - area.height) / 2).coerceAtLeast(0f),
    )
}
