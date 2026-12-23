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
}
