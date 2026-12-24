package com.example.foldableui.feature.calendar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.foldableui.day.Day
import com.example.foldableui.day.Event
import com.example.foldableui.day.long
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.colors
import java.time.LocalDate

private const val MOST_MARKS = 3
private val SlipInset = 3.dp
private val SlipRadius = 14.dp

/** One day: its number, and a small square of paper for each of the first few events. */
@Composable
internal fun DayCell(
    date: LocalDate,
    events: List<Event>,
    isInMonth: Boolean,
    isChosen: Boolean,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheet = Orime.sheet
    val haptics = LocalHapticFeedback.current
    val resting = if (isInMonth) sheet.onGround else sheet.onGroundSoft
    val ink by animateColorAsState(
        if (isChosen) sheet.onFront else resting,
        Motion.settle(),
        label = "ink"
    )
    val marks = events.take(MOST_MARKS)
        .map { if (isChosen) ink else it.kind.sheet.colors(sheet.isDark).front }
    Box(
        modifier
            .fillMaxHeight()
            .selectable(isChosen) {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onChoose()
            }
            .semantics {
                contentDescription =
                    "${date.long()}, ${countOf(events).replaceFirstChar(Char::lowercase)}"
            }
            .drawBehind {
                if (date == Day.date) drawSlip(
                    Rect(Offset.Zero, size),
                    sheet.mark,
                    Stroke(2.dp.toPx())
                )
                drawMarks(marks)
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "${date.dayOfMonth}",
            modifier = Modifier.padding(bottom = 7.dp),
            color = ink,
            style = if (isInMonth) Orime.type.heading else Orime.type.body,
        )
    }
}

/** The slip of paper behind the chosen day, which slides across the month to the next one. */
@Composable
internal fun ChosenSlip(index: Int, modifier: Modifier) {
    val color = Orime.sheet.front
    val cell = Offset((index % DAYS_IN_WEEK).toFloat(), (index / DAYS_IN_WEEK).toFloat())
    val place by animateOffsetAsState(cell, Motion.settle(), label = "slip")
    Canvas(modifier) {
        val day = Size(size.width / DAYS_IN_WEEK, size.height / WEEKS_SHOWN)
        drawSlip(Rect(Offset(place.x * day.width, place.y * day.height), day), color)
    }
}

private fun DrawScope.drawSlip(cell: Rect, color: Color, outline: Stroke? = null) {
    val side = cell.minDimension - 2 * SlipInset.toPx()
    val topLeft = cell.center - Offset(side / 2, side / 2)
    val corner = CornerRadius(SlipRadius.toPx())
    if (outline == null) {
        drawRoundRect(color, topLeft, Size(side, side), corner)
    } else {
        drawRoundRect(color, topLeft, Size(side, side), corner, style = outline)
    }
}

private fun DrawScope.drawMarks(colors: List<Color>) {
    val side = 5.5.dp.toPx()
    val gap = 9.dp.toPx()
    colors.forEachIndexed { index, color ->
        val middle =
            Offset(center.x + (index - (colors.size - 1) / 2f) * gap, center.y + 13.dp.toPx())
        rotate(45f, middle) {
            drawRect(
                color,
                middle - Offset(side / 2, side / 2),
                Size(side, side)
            )
        }
    }
}
