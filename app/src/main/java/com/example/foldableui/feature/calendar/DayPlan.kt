package com.example.foldableui.feature.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.day.Day
import com.example.foldableui.day.Event
import com.example.foldableui.day.EventKind
import com.example.foldableui.day.FreeTime
import com.example.foldableui.day.clock
import com.example.foldableui.day.timeSpan
import com.example.foldableui.ui.components.PaperCard
import com.example.foldableui.ui.components.PaperIconButton
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.theme.ControlRadius
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.colors
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TimeWidth = 48.dp
private const val MOST_COMING_UP = 4
private val shortDate = DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK)

/** One line of the chosen day: something planned, or time that is still free. */
internal sealed interface DayEntry {
    val start: LocalTime

    data class Planned(val event: Event) : DayEntry {
        override val start get() = event.start
    }

    data class Free(val time: FreeTime) : DayEntry {
        override val start get() = time.start
    }
}

internal val CalendarState.entries: List<DayEntry>
    get() = (on(selected).map(DayEntry::Planned) + freeTimes.map(DayEntry::Free)).sortedBy { it.start }

@Composable
internal fun PlanHeader(calendar: CalendarState, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("The plan", Modifier.weight(1f), style = Orime.type.title)
        PaperIconButton(
            icon = R.drawable.ic_add,
            label = "Add an event",
            onClick = { calendar.startAdding() },
            container = Orime.sheet.front,
            tint = Orime.sheet.onFront,
        )
    }
}

/** What is planned, with the free hours in between as places to plan something else. */
@Composable
internal fun PlanEntries(entries: List<DayEntry>, calendar: CalendarState, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        entries.forEach { entry ->
            when (entry) {
                is DayEntry.Planned -> PlannedEvent(entry.event)
                is DayEntry.Free -> FreeHours(entry.time) { calendar.startAdding(entry.time.start) }
            }
        }
        if (entries.isEmpty()) {
            Text("Nothing is planned. The whole day is free.", color = Orime.sheet.onGroundSoft, style = Orime.type.body)
        }
    }
}

@Composable
private fun PlannedEvent(event: Event) {
    val sheet = Orime.sheet
    val isOver = event.date < Day.date || event.date == Day.date && event.end <= Day.now
    val ink = if (isOver) sheet.onGroundSoft else sheet.onGround
    PaperCard(Modifier.fillMaxWidth(), contentColor = ink) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.width(TimeWidth).padding(top = 2.dp)) {
                Text(event.start.clock(), style = Orime.type.label)
                Text(event.end.clock(), color = sheet.onGroundSoft, style = Orime.type.label)
            }
            Column(Modifier.weight(1f)) {
                Text(event.title, style = Orime.type.heading)
                Text(event.place, color = sheet.onGroundSoft, style = Orime.type.label)
                if (event.note.isNotEmpty()) Text(event.note, Modifier.padding(top = 4.dp), style = Orime.type.body)
            }
            KindFigure(event.kind, Modifier.size(38.dp))
        }
    }
}

@Composable
private fun KindFigure(kind: EventKind, modifier: Modifier) {
    val dark = Orime.sheet.isDark
    FoldedPaper(kind.figure, modifier, remember(kind, dark) { kind.sheet.colors(dark) })
}

@Composable
private fun FreeHours(time: FreeTime, onPlan: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Plan something", role = Role.Button, onClick = onPlan)
            .clip(ControlShape)
            .dashedOutline(Orime.sheet.onGroundSoft)
            .heightIn(min = 52.dp)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(time.start.clock(), Modifier.width(TimeWidth), style = Orime.type.label)
        Text("${timeSpan(time.minutes)} free", Modifier.weight(1f), style = Orime.type.body)
        Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(20.dp))
    }
}

/** The dashes that mark a fold still to be made in an origami diagram. */
private fun Modifier.dashedOutline(color: Color): Modifier = drawBehind {
    val width = 1.5.dp.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))
    inset(width / 2) {
        drawRoundRect(color, cornerRadius = CornerRadius(ControlRadius.toPx()), style = Stroke(width, pathEffect = dash))
    }
}

/** The next few events after the chosen day. Tapping one turns to its day. */
@Composable
internal fun ComingUp(calendar: CalendarState, modifier: Modifier = Modifier) {
    val events = calendar.comingUp.take(MOST_COMING_UP)
    if (events.isEmpty()) return
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        Text("Coming up", style = Orime.type.title)
        events.forEach { event -> ComingEvent(event, onOpen = { calendar.select(event.date) }) }
    }
}

@Composable
private fun ComingEvent(event: Event, onOpen: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Turn to this day", role = Role.Button, onClick = onOpen)
            .heightIn(min = 60.dp),
        Arrangement.spacedBy(14.dp),
        Alignment.CenterVertically,
    ) {
        KindFigure(event.kind, Modifier.size(34.dp))
        Column(Modifier.weight(1f)) {
            Text(event.title, style = Orime.type.heading)
            Text("${event.date.short()}, ${event.start.clock()}", color = Orime.sheet.onGroundSoft, style = Orime.type.label)
        }
    }
}

private fun LocalDate.short(): String = format(shortDate)
