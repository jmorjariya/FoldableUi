package com.example.foldableui.feature.calendar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.foldableui.day.Event
import com.example.foldableui.day.EventKind
import com.example.foldableui.day.long
import com.example.foldableui.day.minutesAt
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.motion.LeafPad
import com.example.foldableui.ui.paper.Creases
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.paper.creased
import com.example.foldableui.ui.theme.CardRadius
import com.example.foldableui.ui.theme.CardShape
import com.example.foldableui.ui.theme.Orime
import java.time.LocalDate

/** How much of the two leaves underneath shows below the one on top. */
private val Peek = 4.dp
private const val LEAVES_BELOW = 2
private val HoleRadius = 5.dp
private val LargestFigure = 200.dp

/** What the words beside the figure take up with letters of the usual size. */
private val WordsWidth = 120.dp

/** A pad with one leaf for every day of the year. Choosing another day turns the leaves up to it. */
@Composable
internal fun DayPad(calendar: CalendarState, fillsPage: Boolean, modifier: Modifier = Modifier) {
    val size = if (fillsPage) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
    LeafPad(
        calendar.selected,
        { it.toEpochDay() },
        Orime.sheet.shadow,
        modifier.leavesBelow()
    ) { date ->
        DayLeaf(date, calendar.on(date), size)
    }
}

@Composable
private fun DayLeaf(date: LocalDate, events: List<Event>, modifier: Modifier) {
    val sheet = Orime.sheet
    CompositionLocalProvider(LocalContentColor provides sheet.onFront) {
        Box(modifier
            .clip(CardShape)
            .creased(sheet.front, Creases.Slant)
            .punched()) {
            // Fits into whatever height the text beside it needs, or the page gives.
            Box(
                Modifier
                    .matchParentSize()
                    .padding(
                        start = WordsWidth * LocalDensity.current.fontScale,
                        end = 18.dp,
                        top = 26.dp,
                        bottom = 14.dp
                    ), Alignment.BottomEnd
            ) {
                val figure = events.mainKind()?.figure ?: Figures.FortuneTeller
                FoldedPaper(
                    figure,
                    Modifier
                        .sizeIn(maxWidth = LargestFigure, maxHeight = LargestFigure)
                        .aspectRatio(1f),
                    sheet.turnedOver()
                )
            }
            Column(Modifier.padding(start = 20.dp, top = 20.dp, bottom = 16.dp)) {
                FittingText("${date.dayOfMonth}", Orime.type.hero)
                Text(date.long().substringBefore(' '), style = Orime.type.heading)
                Text(countOf(events), style = Orime.type.label)
            }
        }
    }
}

/** What the day is mostly about: whatever takes longest. */
private fun List<Event>.mainKind(): EventKind? =
    maxByOrNull { minutesAt(it.end) - minutesAt(it.start) }?.kind

internal fun countOf(events: List<Event>): String = when (events.size) {
    0 -> "Nothing planned"
    1 -> "1 event"
    else -> "${events.size} events"
}

/** Two holes at the top, where the pad hangs from. */
@Composable
private fun Modifier.punched(): Modifier {
    val hole = lerp(Orime.sheet.front, Orime.sheet.shadow, 0.6f)
    return drawWithContent {
        drawContent()
        listOf(0.36f, 0.64f).forEach {
            drawCircle(
                hole,
                HoleRadius.toPx(),
                Offset(size.width * it, 13.dp.toPx())
            )
        }
    }
}

@Composable
private fun Modifier.leavesBelow(): Modifier {
    val sheet = Orime.sheet
    val radius = CardRadius
    return drawBehind {
        val leaf = size.copy(height = size.height - (Peek * LEAVES_BELOW).toPx())
        for (depth in LEAVES_BELOW downTo 1) {
            val color = lerp(sheet.front, sheet.shadow, 0.16f * depth)
            drawRoundRect(
                color,
                Offset(0f, (Peek * depth).toPx()),
                leaf,
                CornerRadius(radius.toPx())
            )
        }
    }.padding(bottom = Peek * LEAVES_BELOW)
}
