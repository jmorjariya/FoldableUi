package com.example.foldableui.feature.calendar

import android.os.Bundle
import androidx.compose.runtime.Immutable
import com.example.foldableui.day.Event
import com.example.foldableui.day.EventKind
import com.example.foldableui.day.timeAt
import java.time.LocalDate
import java.time.LocalTime

private const val MINUTES_IN_HOUR = 60

internal fun nextQuarter(minutes: Int): Int =
    (minutes + EventDraft.QUARTER - 1) / EventDraft.QUARTER * EventDraft.QUARTER

/** An event that is still being written. Its times are minutes of the day, in steps of a quarter of an hour. */
@Immutable
data class EventDraft(
    val date: LocalDate,
    val start: Int,
    val length: Int = USUAL_LENGTH,
    val kind: EventKind = EventKind.Walk,
) {
    val starts: LocalTime get() = timeAt(start)
    val ends: LocalTime get() = timeAt(start + length)
    val longest: Int get() = (LATEST - start).coerceAtMost(LONGEST)

    fun startingAt(minutes: Int): EventDraft =
        copy(start = minutes.coerceIn(EARLIEST, LATEST - QUARTER)).run { lasting(length) }

    fun lasting(minutes: Int): EventDraft = copy(length = minutes.coerceIn(QUARTER, longest))

    fun toEvent(name: String) =
        Event(date, starts, ends, name.trim().ifEmpty { kind.label }, "Added by you", "", kind)

    fun toBundle() = Bundle().apply {
        putLong("date", date.toEpochDay())
        putInt("start", start)
        putInt("length", length)
        putString("kind", kind.name)
    }

    companion object {
        fun from(bundle: Bundle) = EventDraft(
            date = LocalDate.ofEpochDay(bundle.getLong("date")),
            start = bundle.getInt("start"),
            length = bundle.getInt("length"),
            kind = EventKind.valueOf(bundle.getString("kind", EventKind.Walk.name)),
        )

        const val QUARTER = 15
        const val EARLIEST = 6 * MINUTES_IN_HOUR
        const val LATEST = 24 * MINUTES_IN_HOUR - QUARTER
        const val LONGEST = 4 * MINUTES_IN_HOUR
        const val USUAL_START = 9 * MINUTES_IN_HOUR
        const val USUAL_LENGTH = MINUTES_IN_HOUR
    }
}
