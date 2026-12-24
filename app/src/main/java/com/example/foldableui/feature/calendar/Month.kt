package com.example.foldableui.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.day.Day
import com.example.foldableui.ui.components.CapFontScale
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.PaperIconButton
import com.example.foldableui.ui.components.RoomFor
import com.example.foldableui.ui.components.paperShadow
import com.example.foldableui.ui.fold.sevenAcross
import com.example.foldableui.ui.motion.LeafPad
import com.example.foldableui.ui.motion.Replacing
import com.example.foldableui.ui.theme.CardShape
import com.example.foldableui.ui.theme.Orime
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val SwipeDistance = 48.dp
private const val MONTHS_IN_YEAR = 12L
private const val MAX_LABEL_SCALE = 1.5f
private val weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val monthName = DateTimeFormatter.ofPattern("LLLL", Locale.UK)
private val monthNames = Month.entries.map(monthName::format)

private fun orderOf(month: YearMonth) = month.year * MONTHS_IN_YEAR + month.monthValue

/** The name of the month and the buttons that turn it. */
@Composable
internal fun MonthHeader(calendar: CalendarState, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            RoomFor(monthNames, Orime.type.title, Modifier.fillMaxWidth()) {
                Replacing(calendar.month.format(monthName)) { FittingText(it, Orime.type.title) }
            }
            Replacing("${calendar.month.year}") {
                Text(
                    it,
                    Modifier.fillMaxWidth(),
                    Orime.sheet.onGroundSoft,
                    style = Orime.type.label
                )
            }
        }
        val isAway = calendar.selected != Day.date || calendar.month != YearMonth.from(Day.date)
        PaperIconButton(
            R.drawable.ic_today,
            "Back to today",
            calendar::backToToday,
            enabled = isAway
        )
        PaperIconButton(R.drawable.ic_chevron_left, "Previous month", { calendar.turn(-1) })
        PaperIconButton(R.drawable.ic_chevron_right, "Next month", { calendar.turn(1) })
    }
}

/** Six weeks of days. Dragging sideways turns to the month before or after. */
@Composable
internal fun MonthDays(calendar: CalendarState, dayHeight: Dp, modifier: Modifier = Modifier) {
    val size = modifier
        .sevenAcross()
        .turnBySwiping(calendar)
    LeafPad(calendar.month, ::orderOf, Orime.sheet.shadow, size) { month ->
        Column(
            Modifier
                .fillMaxWidth()
                .paperShadow()
                .clip(CardShape)
                .background(Orime.sheet.raised)
                .padding(vertical = 10.dp)
        ) {
            Weekdays()
            Days(remember(month) { daysAround(month) }, month, calendar, dayHeight)
        }
    }
}

@Composable
private fun Modifier.turnBySwiping(calendar: CalendarState): Modifier {
    val farEnough = with(LocalDensity.current) { SwipeDistance.toPx() }
    var dragged by remember { mutableFloatStateOf(0f) }
    return draggable(
        state = rememberDraggableState { dragged += it },
        orientation = Orientation.Horizontal,
        onDragStarted = { dragged = 0f },
        onDragStopped = { if (abs(dragged) > farEnough) calendar.turn(if (dragged < 0) 1 else -1) },
    )
}

@Composable
private fun Weekdays() {
    CapFontScale(MAX_LABEL_SCALE) {
        Row(Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {}) {
            weekdays.forEach {
                FittingText(
                    it,
                    Orime.type.small,
                    Modifier.weight(1f),
                    Orime.sheet.onGroundSoft,
                    TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun Days(days: List<LocalDate>, month: YearMonth, calendar: CalendarState, dayHeight: Dp) {
    val chosen = days.indexOf(calendar.selected)
    Box {
        if (chosen >= 0) ChosenSlip(chosen, Modifier.matchParentSize())
        Column {
            days.chunked(DAYS_IN_WEEK)
                .forEach { Week(it, month, calendar, Modifier.height(dayHeight)) }
        }
    }
}

@Composable
private fun Week(
    days: List<LocalDate>,
    month: YearMonth,
    calendar: CalendarState,
    modifier: Modifier
) {
    Row(modifier.fillMaxWidth()) {
        days.forEach { date ->
            DayCell(
                date = date,
                events = calendar.on(date),
                isInMonth = YearMonth.from(date) == month,
                isChosen = date == calendar.selected,
                onChoose = { calendar.select(date) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
