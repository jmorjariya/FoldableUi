package com.example.foldableui.feature.move

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.foldableui.app.StatusBarOver
import com.example.foldableui.day.grouped
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.RollingText
import com.example.foldableui.ui.components.SheetPanel
import com.example.foldableui.ui.components.isPageFullWidth
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.Replacing
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.OnSheet
import com.example.foldableui.ui.theme.Orime

/** What the climb and the walk take up under the rosette on a phone, dock included. */
private val ClimbHeight = 470.dp
private const val LEAST_GOALS = 0.42f
private const val MOST_GOALS = 0.52f

/** Any smaller, and the pleats of the rosette run into each other. */
private val LeastRosette = 120.dp

/** Narrower than this, with letters of the usual size, a goal has its icon on top instead of beside the number. */
private val RoomForIcons = 300.dp

/** The goals of the day on one page, and on the other this morning's climb and the next walk. */
@Composable
fun MoveScreen(move: MoveState) {
    val coloured = Orime.sheet.colourSideUp()
    val leastGoals = (LEAST_GOALS * LocalDensity.current.fontScale).coerceAtMost(MOST_GOALS)
    StatusBarOver(if (isPageFullWidth) coloured.ground else null)
    FoldPages(
        first = { SheetPanel({ coloured.ground }) { OnSheet(coloured) { DayPage(move) } } },
        second = { ClimbPage(move) },
        share = (1f - ClimbHeight / LocalFold.current.window.height).coerceIn(
            leastGoals,
            MOST_GOALS
        ),
    )
}

@Composable
private fun DayPage(move: MoveState) {
    if (hasWidePages) {
        Row(Modifier
            .fillMaxSize()
            .pagePadding(vertical = 18.dp), Arrangement.spacedBy(28.dp)) {
            Column(Modifier
                .weight(1f)
                .fillMaxHeight(), Arrangement.SpaceBetween) {
                Headline(move)
                Goals(move)
            }
            Rosette(move, Modifier
                .weight(1f)
                .fillMaxHeight()
                .unfoldIn(2))
        }
    } else {
        PicturePage(
            margin = 14.dp,
            spacing = 12.dp,
            least = LeastRosette,
            above = { Headline(move) },
            picture = { Rosette(move, Modifier.unfoldIn(2)) },
            below = { Goals(move) },
        )
    }
}

@Composable
private fun Headline(move: MoveState) {
    Column(Modifier.unfoldIn(1)) {
        RollingText(move.count(move.chosen).grouped(), Orime.type.hero)
        Replacing(move.chosen) {
            Text(
                move.remark(it),
                color = Orime.sheet.onGroundSoft,
                style = Orime.type.label
            )
        }
    }
}

@Composable
private fun Goals(move: MoveState) = BoxWithConstraints(Modifier.unfoldIn(3)) {
    val isNarrow = maxWidth < RoomForIcons * LocalDensity.current.fontScale
    Row(Modifier
        .fillMaxWidth()
        .selectableGroup(), Arrangement.spacedBy(8.dp)) {
        Measure.entries.forEach { measure ->
            Goal(
                measure,
                move.count(measure),
                measure == move.chosen,
                isNarrow,
                Modifier.weight(1f)
            ) { move.chosen = measure }
        }
    }
}

@Composable
private fun Goal(
    measure: Measure,
    count: Int,
    isChosen: Boolean,
    isNarrow: Boolean,
    modifier: Modifier,
    onChoose: () -> Unit
) {
    val container by animateColorAsState(
        if (isChosen) Orime.sheet.line else Color.Transparent,
        Motion.settle(),
        label = "goal"
    )
    val choice = modifier
        .clip(ControlShape)
        .background(container)
        .selectable(isChosen, role = Role.RadioButton, onClick = onChoose)
        .semantics { contentDescription = "${count.grouped()} ${measure.unit}" }
        .padding(horizontal = 6.dp, vertical = 9.dp)
    if (isNarrow) {
        Column(choice, Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
            GoalIcon(measure)
            GoalNumber(measure, count, Alignment.CenterHorizontally)
        }
    } else {
        Row(
            choice,
            Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            Alignment.CenterVertically
        ) {
            GoalIcon(measure)
            GoalNumber(measure, count, Alignment.Start)
        }
    }
}

@Composable
private fun GoalIcon(measure: Measure) =
    Icon(painterResource(measure.icon), contentDescription = null, Modifier.size(20.dp))

@Composable
private fun GoalNumber(measure: Measure, count: Int, alignment: Alignment.Horizontal) =
    Column(horizontalAlignment = alignment) {
        RollingText(count.grouped(), Orime.type.heading)
        FittingText(measure.unit, Orime.type.small, color = Orime.sheet.onGroundSoft, maxLines = 1)
    }
