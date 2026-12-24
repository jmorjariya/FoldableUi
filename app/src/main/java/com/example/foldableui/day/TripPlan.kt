package com.example.foldableui.day

import com.example.foldableui.day.EventKind.Call
import com.example.foldableui.day.EventKind.Market
import com.example.foldableui.day.EventKind.Meal
import com.example.foldableui.day.EventKind.Paper
import com.example.foldableui.day.EventKind.Shrine
import com.example.foldableui.day.EventKind.Temple
import com.example.foldableui.day.EventKind.Travel
import com.example.foldableui.day.EventKind.Walk
import java.time.LocalTime

/** Noor's November: people and businesses are invented, the places are real. */
internal val tripPlan: List<Event> = listOf(
    plan(
        2,
        "16:30",
        "18:00",
        "Arrive in Kyoto",
        "Kyoto Station",
        "Kenji has left the key inside the lantern.",
        Travel
    ),
    plan(
        5,
        "10:00",
        "12:30",
        "Kurotani paper village",
        "Ayabe",
        "They have made washi here for eight hundred years.",
        Paper
    ),
    plan(
        8,
        "9:00",
        "10:30",
        "Tenryu-ji garden",
        "Arashiyama",
        "The hills behind it are part of the garden.",
        Temple
    ),
    plan(
        11,
        "14:00",
        "15:30",
        "Tea with Etsuko",
        "Okazaki",
        "She is lending me The Book of Tea.",
        Meal
    ),
    plan(
        14,
        "10:00",
        "13:00",
        "Indigo dyeing",
        "Ohara",
        "Wear something that is allowed to turn blue.",
        Paper
    ),
    plan(16, "11:00", "11:45", "Call home", "Machiya", "Mum wants to see the garden.", Call),

    plan(
        19,
        "7:00",
        "9:30",
        "Fushimi Inari",
        "Fushimi",
        "Up through the gates before the crowds. 233 metres to the summit.",
        Shrine
    ),
    plan(
        19,
        "10:15",
        "11:30",
        "Nishiki Market",
        "Nakagyo",
        "White miso and sansho for tonight.",
        Market
    ),
    plan(
        19,
        "14:00",
        "16:00",
        "Paper workshop",
        "Okazaki",
        "With Etsuko Mori. Bring something you have folded.",
        Paper
    ),
    plan(
        19,
        "17:45",
        "19:00",
        "Kiyomizu by lantern light",
        "Higashiyama",
        "Meet Leif at the main gate.",
        Temple
    ),
    plan(
        19,
        "19:45",
        "21:00",
        "Cook nasu dengaku",
        "Machiya",
        "Everything is in the kitchen already.",
        Meal
    ),

    plan(
        20,
        "9:00",
        "10:30",
        "Philosopher's Path",
        "Sakyo",
        "Two kilometres along the canal.",
        Walk
    ),
    plan(
        20,
        "13:00",
        "13:45",
        "Call with Studio Halden",
        "Machiya",
        "Proofs for the spring prints.",
        Call
    ),
    plan(
        20,
        "18:30",
        "21:00",
        "Dinner in Pontocho",
        "Nakagyo",
        "A table for two above the river.",
        Meal
    ),
    plan(
        21,
        "8:24",
        "10:39",
        "Train to Tokyo",
        "Kyoto Station",
        "Car 7, seat 12E. Fuji is on that side.",
        Travel
    ),
    plan(24, "9:00", "12:00", "Print fair", "Tokyo", "Stand 14, with Studio Halden.", Market),
    plan(
        27,
        "19:00",
        "21:00",
        "Last night in Yanaka",
        "Tokyo",
        "The small place with eight seats.",
        Meal
    ),
    plan(29, "10:50", "13:00", "Flight home", "Haneda", "Leave the hotel at 7:30.", Travel),
)

private fun plan(
    day: Int,
    start: String,
    end: String,
    title: String,
    place: String,
    note: String,
    kind: EventKind
) =
    Event(Day.date.withDayOfMonth(day), start.toTime(), end.toTime(), title, place, note, kind)

private fun String.toTime(): LocalTime = LocalTime.parse(padStart(length = 5, padChar = '0'))
