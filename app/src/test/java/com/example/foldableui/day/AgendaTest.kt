package com.example.foldableui.day

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class AgendaTest {

    private val agenda = Agenda()

    @Test
    fun `the next event is the first that has not started yet`() {
        val next = agenda.next(Day.date, Day.now)

        assertEquals("Paper workshop", next?.title)
        assertEquals(40, next?.minutesFrom(Day.now))
    }

    @Test
    fun `there is nothing next once the last event has started`() {
        assertNull(agenda.next(Day.date, LocalTime.of(20, 0)))
    }

    @Test
    fun `a day lists its events in the order they happen without overlaps`() {
        agenda.events.map { it.date }.distinct().forEach { date ->
            val day = agenda.on(date)
            assertEquals(day.sortedBy { it.start }, day)
            assertTrue("$date", day.zipWithNext().all { (a, b) -> a.end <= b.start })
        }
    }

    @Test
    fun `an event is over, under way or ahead`() {
        val workshop = agenda.next(Day.date, Day.now)!!

        assertEquals(Progress.Ahead, workshop.progressAt(LocalTime.of(13, 59)))
        assertEquals(Progress.UnderWay, workshop.progressAt(LocalTime.of(14, 0)))
        assertEquals(Progress.Over, workshop.progressAt(LocalTime.of(16, 0)))
    }

    @Test
    fun `waiting times read like speech`() {
        assertEquals("In 40 minutes", waitingTime(40))
        assertEquals("In 1 minute", waitingTime(1))
        assertEquals("In 1 hour", waitingTime(60))
        assertEquals("In 2 hours 5 minutes", waitingTime(125))
        assertEquals("Now", waitingTime(0))
    }

    @Test
    fun `free times are the gaps of an hour or more that are still to come`() {
        val wholeDay = agenda.freeTimes(Day.date, after = LocalTime.MIN)
        assertEquals(listOf("11:30 to 14:00", "16:00 to 17:45"), wholeDay.map { "${it.start.clock()} to ${it.end.clock()}" })

        val afterLunch = agenda.freeTimes(Day.date, after = Day.now)
        assertEquals(listOf("16:00 to 17:45"), afterLunch.map { "${it.start.clock()} to ${it.end.clock()}" })
    }

    @Test
    fun `an event that lies inside another one does not leave a gap behind it`() {
        agenda.add(Event(Day.date, LocalTime.of(14, 30), LocalTime.of(14, 45), "Tea", "", "", EventKind.Meal))

        assertEquals(listOf(LocalTime.of(16, 0)), agenda.freeTimes(Day.date, after = Day.now).map { it.start })
    }

    @Test
    fun `an event clashes with whatever it overlaps, but not with its neighbours`() {
        fun clash(start: String, end: String) = agenda.clash(Day.date, LocalTime.parse(start), LocalTime.parse(end))?.title

        assertEquals("Paper workshop", clash("13:30", "14:15"))
        assertEquals("Paper workshop", clash("14:30", "15:00"))
        assertNull(clash("11:30", "14:00"))
        assertNull(clash("16:00", "17:45"))
    }

    @Test
    fun `an event can be added and taken back`() {
        val stamps = Event(Day.date, LocalTime.of(16, 0), LocalTime.of(16, 30), "Buy stamps", "", "", EventKind.Market)

        agenda.add(stamps)
        assertEquals(listOf("Paper workshop", "Buy stamps"), agenda.on(Day.date).drop(2).take(2).map { it.title })

        agenda.remove(stamps)
        assertEquals(5, agenda.on(Day.date).size)
    }

    @Test
    fun `lengths of time read like speech`() {
        assertEquals("1 hour 45 minutes", timeSpan(105))
        assertEquals("1 hour", timeSpan(60))
        assertEquals("15 minutes", timeSpan(15))
    }
}
