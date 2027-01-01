package com.example.foldableui.day

import android.os.Bundle
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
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

/** Time with nothing planned in it. */
@Immutable
data class FreeTime(val start: LocalTime, val end: LocalTime) {
    val minutes: Int get() = Duration.between(start, end).toMinutes().toInt()
}

/** Everything planned for the trip, shared by Today and the calendar. */
@Stable
class Agenda(events: List<Event> = tripPlan) {

    var events: List<Event> by mutableStateOf(events)
        private set

    fun on(date: LocalDate): List<Event> = events.filter { it.date == date }.sortedBy { it.start }

    fun next(date: LocalDate, time: LocalTime): Event? = on(date).firstOrNull { it.start > time }

    fun after(date: LocalDate): List<Event> =
        events.filter { it.date > date }.sortedWith(compareBy({ it.date }, { it.start }))

    /** Whatever else is going on for some of the time from [start] to [end], apart from [itself]. */
    fun clash(date: LocalDate, start: LocalTime, end: LocalTime, itself: Event? = null): Event? =
        on(date).firstOrNull { it !== itself && it.start < end && start < it.end }

    /** Gaps of an hour or more between the events of a day that begin no earlier than [after]. */
    fun freeTimes(date: LocalDate, after: LocalTime): List<FreeTime> {
        val day = on(date)
        return day.drop(1)
            .mapIndexed { index, next ->
                FreeTime(
                    day.take(index + 1).maxOf { it.end },
                    next.start
                )
            }
            .filter { it.start >= after && it.minutes >= HOUR }
    }

    fun add(event: Event) {
        events = events + event
    }

    fun remove(event: Event) {
        events = events - event
    }

    companion object {
        /** Saves what was added. The rest of the trip is the same every time. */
        val Saver: Saver<Agenda, ArrayList<Bundle>> = Saver(
            save = { agenda -> ArrayList((agenda.events - tripPlan.toSet()).map(Event::toBundle)) },
            restore = { added -> Agenda(tripPlan + added.map(Bundle::toEvent)) },
        )
    }
}

private fun Event.toBundle() = Bundle().apply {
    putLong("date", date.toEpochDay())
    putInt("start", start.toSecondOfDay())
    putInt("end", end.toSecondOfDay())
    putString("title", title)
    putString("place", place)
    putString("note", note)
    putString("kind", kind.name)
}

private fun Bundle.toEvent() = Event(
    date = LocalDate.ofEpochDay(getLong("date")),
    start = LocalTime.ofSecondOfDay(getInt("start").toLong()),
    end = LocalTime.ofSecondOfDay(getInt("end").toLong()),
    title = getString("title", ""),
    place = getString("place", ""),
    note = getString("note", ""),
    kind = EventKind.valueOf(getString("kind", EventKind.Walk.name)),
)

private const val HOUR = 60

/** "In 2 hours 5 minutes", the way somebody would say it. */
fun waitingTime(minutes: Int): String {
    if (minutes <= 0) return "Now"
    return "In ${timeSpan(minutes)}"
}

/** "1 hour 45 minutes" */
fun timeSpan(minutes: Int): String =
    listOf(minutes / HOUR to "hour", minutes % HOUR to "minute")
        .filter { (count, _) -> count > 0 }
        .joinToString(" ") { (count, unit) -> "$count $unit" + if (count == 1) "" else "s" }
