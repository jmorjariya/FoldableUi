package com.example.foldableui.feature.calendar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.day.EventKind
import com.example.foldableui.day.asClock
import com.example.foldableui.day.clock
import com.example.foldableui.day.long
import com.example.foldableui.day.minutesAt
import com.example.foldableui.day.timeAt
import com.example.foldableui.ui.components.ActionPhase
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.PagePanel
import com.example.foldableui.ui.components.PaperButton
import com.example.foldableui.ui.components.PaperField
import com.example.foldableui.ui.components.PaperIconButton
import com.example.foldableui.ui.components.PaperStepper
import com.example.foldableui.ui.fold.Page
import com.example.foldableui.ui.fold.WideColumns
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.fold.keepClearOfKeyboard
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.DyedFigure
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime

private const val KINDS_IN_ROW = 4

/** The sheet a new event is written on. Nothing on it moves, whatever is chosen or while it is being added. */
@Composable
internal fun NewEvent(calendar: CalendarState, draft: EventDraft, onAdd: () -> Unit) {
    PagePanel(background = Modifier.background(Orime.sheet.ground)) {
        if (hasWidePages) {
            WideColumns(
                first = { Page(Modifier.keepClearOfKeyboard()) { What(calendar, draft) } },
                second = { Page { WhenAndAdd(calendar, draft, onAdd) } },
            )
        } else {
            Page(Modifier.keepClearOfKeyboard()) {
                What(calendar, draft)
                WhenAndAdd(calendar, draft, onAdd)
            }
        }
    }
}

@Composable
private fun What(calendar: CalendarState, draft: EventDraft) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            FittingText("New event", Orime.type.title)
            Text(draft.date.long(), color = Orime.sheet.onGroundSoft, style = Orime.type.body)
        }
        PaperIconButton(
            R.drawable.ic_close,
            "Close without adding",
            calendar::close,
            enabled = calendar.adding.phase == ActionPhase.Idle
        )
    }
    PaperField(
        calendar.name,
        "What is it called?",
        Modifier.fillMaxWidth(),
        isLocked = calendar.adding.phase != ActionPhase.Idle
    )
    Column(Modifier.selectableGroup(), Arrangement.spacedBy(6.dp)) {
        EventKind.entries.chunked(KINDS_IN_ROW).forEach { row ->
            KindRow(row, draft.kind) { kind -> calendar.change { copy(kind = kind) } }
        }
    }
}

@Composable
private fun KindRow(kinds: List<EventKind>, chosen: EventKind, onChoose: (EventKind) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        kinds.forEach { kind ->
            KindTile(
                kind,
                isChosen = kind == chosen,
                Modifier.weight(1f)
            ) { onChoose(kind) }
        }
    }
}

/** What the event is about. The chosen figure takes on its colour and folds itself afresh. */
@Composable
private fun KindTile(kind: EventKind, isChosen: Boolean, modifier: Modifier, onChoose: () -> Unit) {
    val sheet = Orime.sheet
    val paper by animateColorAsState(
        if (isChosen) sheet.raised else sheet.raised.copy(alpha = 0f),
        Motion.settle(),
        label = "tile"
    )
    Column(
        modifier
            .selectable(isChosen, role = Role.RadioButton, onClick = onChoose)
            .clip(ControlShape)
            .background(paper)
            .heightIn(min = 78.dp)
            .padding(vertical = 10.dp),
        Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        DyedFigure(kind.figure, kind.sheet, isChosen, Modifier.size(36.dp))
        Text(kind.label, style = Orime.type.small)
    }
}

@Composable
private fun WhenAndAdd(calendar: CalendarState, draft: EventDraft, onAdd: () -> Unit) {
    LabelledStepper("Starts") {
        PaperStepper(
            value = draft.start,
            onValueChange = { calendar.change { startingAt(it) } },
            range = EventDraft.EARLIEST..EventDraft.LATEST - EventDraft.QUARTER,
            label = "Start",
            step = EventDraft.QUARTER,
            valueWidth = 62.dp,
            widest = "00:00",
            format = { timeAt(it).clock() },
        )
    }
    LabelledStepper("Lasts") {
        PaperStepper(
            value = draft.length,
            onValueChange = { calendar.change { lasting(it) } },
            range = EventDraft.QUARTER..draft.longest,
            label = "Length",
            step = EventDraft.QUARTER,
            valueWidth = 62.dp,
            widest = "00:00",
            format = Int::asClock,
        )
    }
    DayRibbon(calendar, draft)
    val clash = calendar.clashOf(draft)
    Text(
        if (clash == null) "You are free then." else "Overlaps with ${clash.title}.",
        style = Orime.type.body
    )
    PaperButton("Add to the day", onAdd, Modifier.fillMaxWidth(), phase = calendar.adding.phase)
}

@Composable
private fun LabelledStepper(label: String, stepper: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = Orime.type.heading)
        stepper()
    }
}

private val RibbonHeight = 34.dp
private val hoursShown = listOf(6, 12, 18, 24)

/** The day as a strip of paper from six in the morning to midnight, with the new event sliding along it. */
@Composable
private fun DayRibbon(calendar: CalendarState, draft: EventDraft) {
    val sheet = Orime.sheet
    val start by animateFloatAsState(shareOfDay(draft.start), Motion.settle(), label = "start")
    val end by animateFloatAsState(
        shareOfDay(draft.start + draft.length),
        Motion.settle(),
        label = "end"
    )
    val planned = calendar.on(draft.date)
        .map { shareOfDay(minutesAt(it.start)) to shareOfDay(minutesAt(it.end)) }
    Column(Modifier.clearAndSetSemantics {}, Arrangement.spacedBy(4.dp)) {
        Canvas(Modifier
            .fillMaxWidth()
            .height(RibbonHeight)) {
            val corner = CornerRadius(5.dp.toPx())
            fun block(from: Float, to: Float, color: Color, inset: Float) = drawRoundRect(
                color,
                Offset(size.width * from, inset),
                Size(size.width * (to - from), size.height - 2 * inset),
                corner,
            )
            block(0f, 1f, sheet.line, inset = 9.dp.toPx())
            planned.forEach { (from, to) ->
                block(
                    from,
                    to,
                    sheet.onGroundSoft,
                    inset = 9.dp.toPx()
                )
            }
            block(start, end, sheet.mark, inset = 0f)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            hoursShown.forEach {
                Text(
                    "$it:00",
                    color = sheet.onGroundSoft,
                    style = Orime.type.small
                )
            }
        }
    }
}

private fun shareOfDay(minutes: Int): Float {
    val from = hoursShown.first() * 60f
    return (minutes - from) / (hoursShown.last() * 60f - from)
}
