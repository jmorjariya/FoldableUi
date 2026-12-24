package com.example.foldableui.feature.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.day.Event
import com.example.foldableui.day.Progress
import com.example.foldableui.day.clock
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.clockWidth
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.paper.PACKED
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.colors
import java.time.LocalTime

private val PleatDepth = 7.dp
private const val PLEAT_SHADE = 0.7f

/** How far the paper of something that is over sinks into the desk. */
private const val OVER_FADE = 0.55f
private val sunset = LocalTime.of(16, 49)

/**
 * The day on one strip of paper, folded back and forth with a panel for each event. What is over is
 * folded up and what is ahead lies open; tapping turns a panel the other way. [turnedOver] lists the
 * [panel]s that somebody has turned.
 */
@Composable
internal fun DayStrip(
    events: List<Event>,
    now: LocalTime,
    turnedOver: List<String>,
    modifier: Modifier = Modifier,
    onTurn: (String) -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        events.forEachIndexed { index, event ->
            val previousStart = events.getOrNull(index - 1)?.start ?: LocalTime.MIN
            if (now in previousStart..event.start) Marker(
                "Now, ${now.clock()}",
                R.drawable.ic_schedule
            )
            if (sunset in previousStart..event.start) Marker(
                "Sunset, ${sunset.clock()}",
                R.drawable.ic_wb_twilight
            )
            val isAhead = event.progressAt(now) != Progress.Over
            Panel(event, index, isAhead, isOpen = isAhead != (event.panel in turnedOver)) {
                onTurn(
                    event.panel
                )
            }
        }
    }
}

/** Tells an event from the others of its day, even from one with the same title. */
private val Event.panel: String get() = "$start $title"

/** A moment between two events. */
@Composable
private fun Marker(text: String, icon: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, top = 9.dp, bottom = 9.dp),
        Arrangement.spacedBy(8.dp),
        Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            Modifier.size(18.dp),
            tint = Orime.sheet.mark
        )
        Text(text, style = Orime.type.label)
    }
}

@Composable
private fun Panel(event: Event, index: Int, isAhead: Boolean, isOpen: Boolean, onTurn: () -> Unit) {
    val sheet = Orime.sheet
    val ink = if (isAhead) sheet.onGround else sheet.onGroundSoft
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(
                onClickLabel = if (isOpen) "Fold up" else "Unfold",
                role = Role.Button,
                onClick = onTurn
            )
            .semantics { stateDescription = if (isOpen) "Unfolded" else "Folded up" }
            .pleat(
                index,
                if (isAhead) sheet.raised else lerp(sheet.raised, sheet.ground, OVER_FADE),
                Orime.paper.shade
            )
            .heightIn(min = 50.dp)
            .padding(start = 14.dp, end = 18.dp, top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                event.start.clock(),
                Modifier.width(clockWidth),
                color = ink,
                style = Orime.type.label
            )
            FittingText(event.title, Orime.type.heading, Modifier.weight(1f), ink)
            PanelFigure(event, isOpen)
        }
        AnimatedVisibility(
            visible = isOpen,
            enter = expandVertically(Motion.glide()) + fadeIn(Motion.settle()),
            exit = shrinkVertically(Motion.glide()) + fadeOut(Motion.crisp()),
        ) {
            Column(Modifier.padding(start = clockWidth, top = 3.dp)) {
                FittingText(
                    "${event.place}, until ${event.end.clock()}",
                    Orime.type.label,
                    color = ink
                )
                FittingText(event.note, Orime.type.body, color = sheet.onGroundSoft)
            }
        }
    }
}

/** Folded up into a packet with its panel, and opened out again with it. */
@Composable
private fun PanelFigure(event: Event, isOpen: Boolean) {
    val dark = Orime.paper.isDark
    val colors = remember(event.kind, dark) { event.kind.sheet.colors(dark) }
    val fold by animateFloatAsState(if (isOpen) 1f else PACKED, Motion.settle(), label = "figure")
    FoldedPaper(event.kind.figure, Modifier.size(34.dp), colors, progress = { fold })
}

/** One panel of a strip folded back and forth: each leans the other way and catches the light differently. */
private fun Modifier.pleat(index: Int, color: Color, shade: Color): Modifier = drawBehind {
    val lean = PleatDepth.toPx()
    val leansOut = index % 2 == 0
    val top = if (leansOut) 0f else lean
    val bottom = if (leansOut) lean else 0f
    val panel = Path().apply {
        moveTo(top, 0f)
        lineTo(size.width - lean + top, 0f)
        lineTo(size.width - lean + bottom, size.height)
        lineTo(bottom, size.height)
        close()
    }
    drawPath(panel, if (leansOut) color else lerp(color, shade, PLEAT_SHADE))
}
