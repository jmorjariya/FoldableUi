package com.example.foldableui.day

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The one day the app tells. Every screen reads its facts from here, so they always agree. */
object Day {
    const val TRAVELLER = "Noor"
    val date: LocalDate = LocalDate.of(2026, 11, 19)
    val now: LocalTime = LocalTime.of(13, 20)
}

private val NOON = LocalTime.NOON
private val EVENING = LocalTime.of(18, 0)
private val clock = DateTimeFormatter.ofPattern("H:mm", Locale.UK)
private val longDate = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)

fun greeting(time: LocalTime): String = when {
    time < NOON -> "Good morning"
    time < EVENING -> "Good afternoon"
    else -> "Good evening"
}

/** 7:00, 14:00: hours without a leading zero. */
fun LocalTime.clock(): String = format(clock)

/** Thursday 19 November */
fun LocalDate.long(): String = format(longDate)

private const val MINUTES_IN_HOUR = 60

/** 13:20 as 800, for everything that is laid out along the day. */
fun minutesAt(time: LocalTime): Int = time.hour * MINUTES_IN_HOUR + time.minute

fun timeAt(minutes: Int): LocalTime =
    LocalTime.of(minutes / MINUTES_IN_HOUR, minutes % MINUTES_IN_HOUR)
