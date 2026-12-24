package com.example.foldableui.feature.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.components.PaperNotice
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.Page
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.fold.WideColumns
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.motion.UnfoldOver
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.theme.Orime
import kotlinx.coroutines.launch

private val DayHeight = 54.dp

/** The lowest a day can be and still be easy to touch, for the half height of a tabletop. */
private val LowDayHeight = 48.dp

/** The month on one page and the chosen day on the other. A new event unfolds over the day it is for. */
@Composable
fun CalendarScreen(calendar: CalendarState) {
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    val spread = LocalFold.current.spread
    BackHandler(calendar.draft != null, calendar::close)

    val day = @Composable {
        UnfoldOver(
            item = calendar.draft,
            shade = Orime.sheet.shadow,
            under = { DayPage(calendar, scroll) },
            over = { draft ->
                NewEvent(
                    calendar,
                    draft,
                    onAdd = { scope.launch { calendar.add() } })
            },
        )
    }
    Box(Modifier.fillMaxSize()) {
        when (spread) {
            Spread.Single -> day()
            // The month lies on the wider page: the other one shares its width with the dock.
            is Spread.Facing -> FoldPages(first = day, second = { MonthPage(calendar) })
            is Spread.Stacked -> FoldPages(first = {
                if (hasWidePages) WideMonthPage(calendar) else LowMonthPage(
                    calendar
                )
            }, second = day)
        }
        PaperNotice(
            text = calendar.lastAdded?.let { "${it.title} is in the calendar" },
            action = "Undo",
            onAction = calendar::takeBack,
            onGone = calendar::forgetAdded,
            about = calendar.lastAdded,
        )
    }
}

@Composable
private fun DayPage(calendar: CalendarState, scroll: ScrollState) {
    val spread = LocalFold.current.spread
    Page(scroll = scroll) {
        if (hasWidePages) {
            PlanHeader(calendar, Modifier.unfoldIn(0))
            TwoColumns(calendar)
        } else {
            DayPad(calendar, fillsPage = false, Modifier.unfoldIn(0))
            if (spread is Spread.Single) {
                MonthHeader(calendar, Modifier.unfoldIn(1))
                MonthDays(
                    calendar,
                    DayHeight,
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .unfoldIn(2)
                )
            }
            PlanHeader(calendar, Modifier.unfoldIn(3))
            PlanEntries(calendar.entries, calendar, first = 2)
        }
    }
}

/** The day in two columns that are read one after the other. */
@Composable
private fun TwoColumns(calendar: CalendarState) {
    val entries = calendar.entries
    val half = (entries.size + 1) / 2
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        PlanEntries(entries.take(half), calendar, first = 1, Modifier.weight(1f))
        if (entries.size > half) PlanEntries(
            entries.drop(half),
            calendar,
            first = 1 + half,
            Modifier.weight(1f)
        )
    }
}

@Composable
private fun MonthPage(calendar: CalendarState) {
    Page {
        MonthHeader(calendar, Modifier.unfoldIn(1))
        MonthDays(calendar, DayHeight, Modifier
            .align(Alignment.CenterHorizontally)
            .unfoldIn(2))
        ComingUp(calendar, Modifier.unfoldIn(4))
    }
}

@Composable
private fun LowMonthPage(calendar: CalendarState) {
    Page(spacing = 8.dp) {
        MonthHeader(calendar, Modifier.unfoldIn(1))
        MonthDays(calendar, LowDayHeight, Modifier
            .align(Alignment.CenterHorizontally)
            .unfoldIn(2))
    }
}

@Composable
private fun WideMonthPage(calendar: CalendarState) {
    WideColumns(
        first = {
            Column(Modifier
                .fillMaxSize()
                .pagePadding(), Arrangement.spacedBy(14.dp)) {
                MonthHeader(calendar, Modifier.unfoldIn(0))
                DayPad(calendar, fillsPage = true, Modifier
                    .weight(1f)
                    .unfoldIn(1))
            }
        },
        second = { Page { MonthDays(calendar, LowDayHeight, Modifier.unfoldIn(2)) } },
    )
}
