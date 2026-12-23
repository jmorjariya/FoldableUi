package com.example.foldableui.feature.calendar

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.example.foldableui.day.Agenda
import com.example.foldableui.day.Day
import com.example.foldableui.day.EventKind
import com.example.foldableui.day.clock
import com.example.foldableui.ui.components.ActionPhase
import com.example.foldableui.ui.components.PendingAction
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarStateTest {

    private val agenda = Agenda()
    private val calendar = CalendarState(agenda)

    @Test
    fun `every month fills six weeks that start on a Monday`() {
        generateSequence(YearMonth.of(2026, 1)) { it.plusMonths(1) }.take(36).forEach { month ->
            val days = daysAround(month)

            assertEquals("$month", 42, days.size)
            assertEquals("$month", DayOfWeek.MONDAY, days.first().dayOfWeek)
            assertEquals("$month", month.lengthOfMonth(), days.count { YearMonth.from(it) == month })
            assertTrue("$month", days.zipWithNext().all { (a, b) -> a.plusDays(1) == b })
        }
        assertEquals(LocalDate.of(2026, 10, 26), daysAround(YearMonth.of(2026, 11)).first())
    }

    @Test
    fun `choosing a day of a neighbouring month turns to that month`() {
        calendar.select(LocalDate.of(2026, 12, 3))

        assertEquals(YearMonth.of(2026, 12), calendar.month)
        assertEquals(LocalDate.of(2026, 12, 3), calendar.selected)
    }

    @Test
    fun `turning the month leaves the chosen day alone`() {
        calendar.turn(2)
        assertEquals(YearMonth.of(2027, 1), calendar.month)
        assertEquals(Day.date, calendar.selected)

        calendar.backToToday()
        assertEquals(YearMonth.of(2026, 11), calendar.month)
    }

    @Test
    fun `a new event starts at the first hour that is free`() {
        calendar.startAdding()
        assertEquals("16:00", calendar.draft?.starts?.clock())

        calendar.close()
        calendar.select(LocalDate.of(2026, 11, 23))
        calendar.startAdding()
        assertEquals("9:00", calendar.draft?.starts?.clock())
    }

    @Test
    fun `an event never runs past the end of the day`() {
        calendar.startAdding()

        calendar.change { startingAt(23 * 60).lasting(4 * 60) }

        assertEquals("23:00" to "23:45", calendar.draft?.let { it.starts.clock() to it.ends.clock() })
    }

    @Test
    fun `an event keeps its length when it is moved to where there is room for it`() {
        calendar.startAdding()

        calendar.change { lasting(90).startingAt(8 * 60) }

        assertEquals("8:00" to "9:30", calendar.draft?.let { it.starts.clock() to it.ends.clock() })
    }

    @Test
    fun `an added event is planned for the chosen day, and one without a name is called after its kind`() = runTest {
        calendar.startAdding()
        calendar.change { copy(kind = EventKind.Walk) }

        calendar.add()

        assertEquals(listOf("16:00 Walk"), agenda.on(Day.date).filter { it == calendar.lastAdded }.map { "${it.start.clock()} ${it.title}" })
        assertNull(calendar.draft)

        calendar.takeBack()
        assertEquals(5, agenda.on(Day.date).size)
        assertNull(calendar.lastAdded)
    }

    @Test
    fun `an event that has just been added does not clash with itself, but the next one does`() = runTest {
        calendar.startAdding()
        val draft = requireNotNull(calendar.draft)
        val adding = launch { calendar.add() }

        advanceTimeBy(PendingAction.WORK_MILLIS + PendingAction.DONE_MILLIS / 2)
        assertEquals(ActionPhase.Done, calendar.adding.phase)
        assertNull(calendar.clashOf(draft))

        adding.join()
        assertEquals(calendar.lastAdded, calendar.clashOf(draft))
    }

    @Test
    fun `the name stays on the sheet while that is put away, and the next sheet is empty`() {
        calendar.startAdding()
        calendar.name.setTextAndPlaceCursorAtEnd("Riverside walk")

        calendar.close()
        assertEquals("Riverside walk", calendar.name.text.toString())

        calendar.startAdding()
        assertEquals("", calendar.name.text.toString())
    }

    @Test
    fun `an event that is being added cannot be closed halfway, and leaves nothing behind`() = runTest {
        calendar.startAdding()
        val adding = launch { calendar.add() }
        advanceTimeBy(PendingAction.WORK_MILLIS / 2)

        calendar.close()
        assertNotNull(calendar.draft)

        adding.join()
        assertNull(calendar.draft)
        calendar.startAdding()
        advanceTimeBy(PendingAction.DONE_MILLIS * 2)
        assertNotNull(calendar.draft)
    }

    @Test
    fun `an event cannot be changed any more while it is being added`() = runTest {
        calendar.startAdding()
        val before = calendar.draft
        val adding = launch { calendar.add() }
        advanceTimeBy(PendingAction.WORK_MILLIS / 2)

        calendar.change { copy(kind = EventKind.Meal) }

        assertEquals(before, calendar.draft)
        adding.join()
    }
}
