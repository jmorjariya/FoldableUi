package com.example.foldableui.feature.calendar

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foldableui.day.Agenda
import com.example.foldableui.day.Day
import com.example.foldableui.day.Event
import com.example.foldableui.day.FreeTime
import com.example.foldableui.day.minutesAt
import com.example.foldableui.ui.components.PendingAction
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

internal const val DAYS_IN_WEEK = 7
internal const val WEEKS_SHOWN = 6

/** Six whole weeks around [month], whatever its length, so that every month takes up the same space. */
internal fun daysAround(month: YearMonth): List<LocalDate> {
    val first = month.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return List(WEEKS_SHOWN * DAYS_IN_WEEK) { first.plusDays(it.toLong()) }
}

/** The month that is turned to, the day that is chosen, and the event that is being written. */
@Stable
class CalendarState(private val agenda: Agenda) {

    var month: YearMonth by mutableStateOf(YearMonth.from(Day.date))
        private set
    var selected: LocalDate by mutableStateOf(Day.date)
        private set
    var draft by mutableStateOf<EventDraft?>(null)
        private set
    var lastAdded by mutableStateOf<Event?>(null)
        private set

    val name = TextFieldState()
    val adding = PendingAction()

    /** What is still free on the chosen day. Today only counts from now on. */
    val freeTimes: List<FreeTime> get() = agenda.freeTimes(selected, after = if (selected == Day.date) Day.now else LocalTime.MIN)
    val comingUp: List<Event> get() = agenda.after(selected)

    fun on(date: LocalDate): List<Event> = agenda.on(date)

    fun select(date: LocalDate) {
        selected = date
        month = YearMonth.from(date)
    }

    fun turn(months: Long) {
        month = month.plusMonths(months)
    }

    fun backToToday() = select(Day.date)

    fun startAdding(at: LocalTime? = null) {
        draft = EventDraft(selected, at?.let(::minutesAt) ?: firstFreeHour())
    }

    fun change(change: EventDraft.() -> EventDraft) {
        draft = draft?.change()
    }

    fun clashOf(draft: EventDraft): Event? = agenda.clash(draft.date, draft.starts, draft.ends)

    /** Adds what has been written so far. It is added once, even if the screen is left before it is done. */
    suspend fun add() {
        val event = draft?.toEvent(name.text.toString()) ?: return
        try {
            adding.perform {
                agenda.add(event)
                lastAdded = event
            }
        } finally {
            close()
        }
    }

    fun close() {
        draft = null
        name.clearText()
    }

    fun takeBack() {
        lastAdded?.let(agenda::remove)
        lastAdded = null
    }

    fun forgetAdded() {
        lastAdded = null
    }

    private fun firstFreeHour(): Int {
        val from = if (selected == Day.date) nextQuarter(minutesAt(Day.now)) else EventDraft.USUAL_START
        return generateSequence(from) { it + EventDraft.QUARTER }
            .takeWhile { it + EventDraft.USUAL_LENGTH <= EventDraft.LATEST }
            .firstOrNull { clashOf(EventDraft(selected, it)) == null }
            ?: from
    }
}
