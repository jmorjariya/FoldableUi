package com.example.foldableui.feature.atlas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.foldableui.day.clock
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.paperShadow
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.colors
import kotlin.math.roundToInt

private val FigureSize = 44.dp
private val LineWidth = 3.dp
private val RowInset = 10.dp

/** The figures stick out over the ends of the line between them by this much. */
private val LineReach = 9.dp

/** So much of the page's margin is scrolled away that nothing of the row above the first one is left. */
private val HiddenAbove = 13.dp

/** Every stop with the way to the next one. The line between them fills up as the boat moves on the map. */
@Composable
internal fun Timetable(atlas: AtlasState, scroll: ScrollState) {
    var rows by remember { mutableStateOf(emptyMap<Int, Rect>()) }
    val before = rows[atlas.chosen - 1]
    val peek = with(LocalDensity.current) { HiddenAbove.roundToPx() }
    LaunchedEffect(atlas.chosen, before) {
        // The way to the chosen stop begins at the one before it, so that one goes to the top.
        val top = before?.let { it.top.roundToInt() + peek } ?: 0
        if (rows.isNotEmpty()) scroll.animateScrollTo(top, Motion.settle())
    }
    Box {
        ChosenSlip(atlas) { rows }
        Column(Modifier.selectableGroup()) {
            atlas.route.stops.indices.forEach { index ->
                StopAndLeg(
                    atlas,
                    index
                ) { if (rows[index] != it) rows = rows + (index to it) }
            }
        }
    }
}

@Composable
private fun StopAndLeg(atlas: AtlasState, index: Int, onPlaced: (Rect) -> Unit) {
    val entering = Modifier.unfoldIn(index + 2)
    StopRow(
        stop = atlas.route.stops[index],
        isChosen = index == atlas.chosen,
        onChoose = { atlas.choose(index) },
        modifier = entering.onPlaced { onPlaced(it.boundsInParent()) },
    )
    atlas.route.legs.getOrNull(index)?.let { leg -> LegRow(leg, entering) { atlas.boat - index } }
}

/** The sheet of paper under the chosen stop. It slides along when another one is chosen. */
@Composable
private fun ChosenSlip(atlas: AtlasState, rows: () -> Map<Int, Rect>) {
    val position by animateFloatAsState(atlas.chosen.toFloat(), Motion.settle(), label = "slip")
    val first = remember { atlas.chosen + 2 }
    Box(
        Modifier
            .layout { slip, constraints ->
                val from = position.toInt().coerceIn(atlas.route.legs.indices)
                val start = rows()[from] ?: Rect.Zero
                val place = lerp(start, rows()[from + 1] ?: start, position - from)
                val paper = slip.measure(
                    Constraints.fixed(
                        constraints.maxWidth,
                        place.height.roundToInt().coerceAtLeast(0)
                    )
                )
                layout(constraints.maxWidth, 0) { paper.place(0, place.top.roundToInt()) }
            }
            .unfoldIn(first)
            .paperShadow(ControlShape)
            .background(Orime.sheet.raised, ControlShape),
    )
}

@Composable
private fun StopRow(stop: Stop, isChosen: Boolean, onChoose: () -> Unit, modifier: Modifier) {
    val sheet = Orime.sheet
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectable(
                isChosen,
                remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onChoose
            )
            .heightIn(min = 62.dp)
            .padding(horizontal = RowInset, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FoldedPaper(stop.figure, Modifier.size(FigureSize), stop.sheet.colors(sheet.isDark))
        Column(Modifier.weight(1f)) {
            FittingText(stop.title, Orime.type.heading)
            val until =
                stop.event?.let { "${it.place}, until ${it.end.clock()}" } ?: "Where the day begins"
            FittingText(until, Orime.type.label, color = sheet.onGroundSoft)
        }
        stop.event?.let { Text(it.start.clock(), style = Orime.type.heading) }
    }
}

/** How to get to the next stop, and when to set out. [travelled] is the share of this leg that lies behind the boat. */
@Composable
private fun LegRow(leg: Leg, modifier: Modifier, travelled: () -> Float) {
    val sheet = Orime.sheet
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .drawBehind {
                val x = (RowInset + FigureSize / 2).toPx()
                val (top, bottom) = Offset(x, -LineReach.toPx()) to Offset(
                    x,
                    size.height + LineReach.toPx()
                )
                drawLine(sheet.line, top, bottom, LineWidth.toPx(), StrokeCap.Round)
                val share = travelled().coerceIn(0f, 1f)
                if (share > 0f) drawLine(
                    sheet.mark,
                    top,
                    lerp(top, bottom, share),
                    LineWidth.toPx(),
                    StrokeCap.Round
                )
            }
            .padding(horizontal = RowInset),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(FigureSize, 30.dp), Alignment.Center) {
            Box(Modifier
                .size(26.dp)
                .background(sheet.ground, ControlShape), Alignment.Center) {
                Icon(
                    painterResource(leg.way.icon),
                    contentDescription = null,
                    Modifier.size(20.dp),
                    tint = sheet.onGroundSoft
                )
            }
        }
        Text(
            "${leg.minutes} min ${leg.way.label}",
            Modifier.weight(1f),
            color = sheet.onGroundSoft,
            style = Orime.type.label
        )
        Text(leg.leave.clock(), color = sheet.onGroundSoft, style = Orime.type.label)
    }
}
