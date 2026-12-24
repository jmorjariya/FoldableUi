package com.example.foldableui.feature.today

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.app.Destination
import com.example.foldableui.day.Agenda
import com.example.foldableui.day.Day
import com.example.foldableui.day.Event
import com.example.foldableui.day.clock
import com.example.foldableui.day.waitingTime
import com.example.foldableui.ui.components.ButtonTone
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.OpenableCard
import com.example.foldableui.ui.components.PageTitle
import com.example.foldableui.ui.components.PaperButton
import com.example.foldableui.ui.components.PaperIconToggle
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.Page
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.fold.WideColumns
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.paper.Creases
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.paper.creased
import com.example.foldableui.ui.theme.Orime
import java.time.format.TextStyle
import java.util.Locale

/** Where to be next, the whole day on one folded strip, and a tile for everything else that is going on. */
@Composable
fun TodayScreen(
    agenda: Agenda,
    glance: Glance,
    isDark: Boolean,
    onDark: (Boolean) -> Unit,
    onOpen: (Destination) -> Unit,
    onPlay: (Boolean) -> Unit,
) {
    // Kept here, above both layouts, so an opened panel stays open when the device folds.
    var turnedOver by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val next: @Composable ColumnScope.() -> Unit = {
        Header(isDark, onDark)
        agenda.next(Day.date, Day.now)?.let { NextEvent(it, onOpen) }
    }
    val day: @Composable ColumnScope.() -> Unit = {
        DayStrip(agenda.on(Day.date), Day.now, turnedOver, Modifier.unfoldIn(2)) { panel ->
            turnedOver = if (panel in turnedOver) turnedOver - panel else turnedOver + panel
        }
    }
    if (LocalFold.current.spread is Spread.Single) {
        Page {
            next()
            day()
            Tiles(glance, onOpen, onPlay)
        }
    } else {
        FoldPages(first = { PlanPage(next, day) }, second = { TilePage(glance, onOpen, onPlay) })
    }
}

@Composable
private fun PlanPage(
    next: @Composable ColumnScope.() -> Unit,
    day: @Composable ColumnScope.() -> Unit
) {
    if (hasWidePages) {
        WideColumns(first = { Page(content = next) }, second = { Page(content = day) })
    } else {
        Page {
            next()
            day()
        }
    }
}

@Composable
private fun Header(isDark: Boolean, onDark: (Boolean) -> Unit) {
    val weekday = Day.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.UK)
    val month = Day.date.month.getDisplayName(TextStyle.FULL, Locale.UK)
    Row(Modifier
        .fillMaxWidth()
        .unfoldIn(0), verticalAlignment = Alignment.Top) {
        PageTitle(weekday, "${Day.date.dayOfMonth} $month, Kyoto", Modifier.weight(1f))
        PaperIconToggle(
            isDark,
            onDark,
            R.drawable.ic_light_mode,
            R.drawable.ic_dark_mode,
            "Dark paper",
            checkedTint = Orime.sheet.onGround
        )
    }
}

@Composable
private fun NextEvent(event: Event, onOpen: (Destination) -> Unit) {
    val sheet = Orime.sheet
    OpenableCard(
        onClick = { onOpen(Destination.Calendar) },
        onClickLabel = "Open the calendar",
        modifier = Modifier
            .fillMaxWidth()
            .unfoldIn(1),
        contentColor = sheet.onFront,
        background = Modifier.creased(sheet.front, Creases.Fan),
    ) {
        Text(
            waitingTime(event.minutesFrom(Day.now)),
            Modifier.padding(end = 24.dp),
            style = Orime.type.label
        )
        FittingText(event.title, Orime.type.display, Modifier.padding(top = 4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("${event.start.clock()} to ${event.end.clock()}", style = Orime.type.heading)
                Text(event.place, style = Orime.type.body)
            }
            FoldedPaper(event.kind.figure, Modifier.size(92.dp), sheet.turnedOver())
        }
        PaperButton(
            text = "Show the way",
            onClick = { onOpen(Destination.Atlas) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            icon = R.drawable.ic_directions_walk,
            tone = ButtonTone.Back,
        )
    }
}
