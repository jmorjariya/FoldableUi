package com.example.foldableui.day

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.PaperFigure
import com.example.foldableui.ui.theme.Sheet
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

/** What an event is about, and so which figure and sheet stand for it everywhere. */
enum class EventKind(val label: String, val figure: PaperFigure, val sheet: Sheet) {
    Shrine("Shrine", Figures.Torii, Sheet.Vermilion),
    Market("Market", Figures.Aubergine, Sheet.Plum),
    Paper("Paper", Figures.Butterfly, Sheet.Violet),
    Temple("Temple", Figures.MapleLeaf, Sheet.Persimmon),
    Meal("Meal", Figures.Bowl, Sheet.Matcha),
    Walk("Walk", Figures.Fox, Sheet.Azalea),
    Travel("Travel", Figures.Boat, Sheet.Teal),
    Call("Call", Figures.Plane, Sheet.Cobalt),
}

enum class Progress { Over, UnderWay, Ahead }

@Immutable
data class Event(
    val date: LocalDate,
    val start: LocalTime,
    val end: LocalTime,
    val title: String,
    val place: String,
    val note: String,
    val kind: EventKind,
) {
    fun progressAt(time: LocalTime): Progress = when {
        time < start -> Progress.Ahead
        time < end -> Progress.UnderWay
        else -> Progress.Over
    }

    fun minutesFrom(time: LocalTime): Int = Duration.between(time, start).toMinutes().toInt()
}

/** Everything planned for the trip, shared by Today and the calendar. */
@Stable
class Agenda(events: List<Event> = tripPlan) {

    var events: List<Event> by mutableStateOf(events)
        private set

    fun on(date: LocalDate): List<Event> = events.filter { it.date == date }.sortedBy { it.start }

    fun next(date: LocalDate, time: LocalTime): Event? = on(date).firstOrNull { it.start > time }
}

private const val HOUR = 60

/** "In 2 hours 5 minutes", the way somebody would say it. */
fun waitingTime(minutes: Int): String {
    if (minutes <= 0) return "Now"
    val parts = listOf(minutes / HOUR to "hour", minutes % HOUR to "minute")
        .filter { (count, _) -> count > 0 }
        .joinToString(" ") { (count, unit) -> "$count $unit" + if (count == 1) "" else "s" }
    return "In $parts"
}
