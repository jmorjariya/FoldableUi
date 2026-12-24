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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.day.clock
import com.example.foldableui.ui.components.ButtonTone
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.PaperButton
import com.example.foldableui.ui.components.PaperIconButton
import com.example.foldableui.ui.components.RollingText
import com.example.foldableui.ui.components.RoomFor
import com.example.foldableui.ui.fold.LocalPage
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.Replacing
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime
import java.util.Locale
import kotlin.math.roundToInt

/** From this height on there is room for a list of the stops under the mountain. */
private val TallPage = 620.dp

/** Any lower, with letters of the usual size, and the numbers for the height run into each other. */
private val LeastClimb = 100.dp

/** On a wide page the picture gets this much more room than what stands beside it. */
private const val PICTURE_WEIGHT = 1.35f

/** This morning's climb, and under it the walk that comes next. */
@Composable
internal fun ClimbPage(move: MoveState) {
    if (hasWidePages) {
        Row(Modifier
            .fillMaxSize()
            .pagePadding(vertical = 14.dp), Arrangement.spacedBy(28.dp)) {
            ClimbPicture(move, Modifier
                .weight(PICTURE_WEIGHT)
                .fillMaxHeight()
                .unfoldIn(3))
            Column(Modifier
                .weight(1f)
                .fillMaxHeight(), Arrangement.SpaceBetween) {
                Whereabouts(move)
                NextWalk(move)
            }
        }
    } else {
        BoxWithConstraints {
            val isTall = maxHeight - LocalPage.current.bottom >= TallPage
            PicturePage(
                margin = 12.dp,
                spacing = if (isTall) 14.dp else 8.dp,
                least = LeastClimb * LocalDensity.current.fontScale,
                above = { Whereabouts(move) },
                picture = { ClimbPicture(move, Modifier.unfoldIn(3)) },
                below = {
                    if (isTall) Stops(move)
                    NextWalk(move)
                },
            )
        }
    }
}

/** The place under the fox, with the time and the height there. The arrows go from one stop to the next. */
@Composable
private fun Whereabouts(move: MoveState) {
    val place = climb.at(move.share)
    Row(
        Modifier
            .fillMaxWidth()
            .unfoldIn(2),
        Arrangement.spacedBy(8.dp),
        Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            StopName(move.stop.name)
            val along = "%.1f km".format(Locale.UK, place.kilometres)
            RollingText(
                "${place.time.clock()}, ${place.height.roundToInt()} m up, $along",
                Orime.type.label,
                color = Orime.sheet.onGroundSoft,
            )
        }
        Arrow(R.drawable.ic_chevron_left, "Previous stop", move.previousStop) {
            move.share = it.share
        }
        Arrow(R.drawable.ic_chevron_right, "Next stop", move.nextStop) { move.share = it.share }
    }
}

/** In the room that the longest of the names needs, so that the arrows never move. */
@Composable
private fun StopName(name: String) =
    RoomFor(climb.stops.map { it.name }, Orime.type.title, maxLines = 1) {
        Replacing(name) {
            FittingText(
                it,
                Orime.type.title,
                Modifier.semantics { heading() },
                maxLines = 1
            )
        }
    }

@Composable
private fun Arrow(icon: Int, label: String, stop: Stop?, onGo: (Stop) -> Unit) =
    PaperIconButton(
        icon,
        label,
        { stop?.let(onGo) },
        container = Orime.sheet.raised,
        enabled = stop != null
    )

@Composable
private fun Stops(move: MoveState) {
    Column(Modifier
        .fillMaxWidth()
        .unfoldIn(4)
        .selectableGroup()) {
        climb.stops.forEach { stop -> StopRow(stop, stop == move.stop) { move.share = stop.share } }
    }
}

@Composable
private fun StopRow(stop: Stop, isHere: Boolean, onGo: () -> Unit) {
    val container by animateColorAsState(
        if (isHere) Orime.sheet.raised else Color.Transparent,
        Motion.settle(),
        label = "stop"
    )
    val place = climb.at(stop.share)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(ControlShape)
            .background(container)
            .selectable(isHere, role = Role.RadioButton, onClick = onGo)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stop.name, Modifier.weight(1f), style = Orime.type.heading)
        Text(
            "${place.height.roundToInt()} m",
            color = Orime.sheet.onGroundSoft,
            style = Orime.type.label
        )
        RoomFor(climb.stops.map { climb.at(it.share).time.clock() }, Orime.type.heading) {
            Text(
                place.time.clock(),
                Modifier.align(Alignment.CenterEnd),
                style = Orime.type.heading
            )
        }
    }
}

/** One button for everything a walk needs, and a flag to end it. The line above says how it is going. */
@Composable
private fun NextWalk(move: MoveState) {
    val (text, icon) = when (move.stage) {
        WalkStage.Resting -> "Start a walk" to R.drawable.ic_directions_walk
        WalkStage.CountingDown -> "Cancel" to R.drawable.ic_close
        WalkStage.Walking -> "Pause" to R.drawable.ic_pause_fill
        WalkStage.Paused -> "Go on" to R.drawable.ic_play_arrow_fill
    }
    Column(Modifier.unfoldIn(5), Arrangement.spacedBy(8.dp)) {
        Replacing(move.stage) {
            RollingText(
                move.noteOn(it),
                Orime.type.label,
                color = Orime.sheet.onGroundSoft
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PaperButton(
                text,
                move::startOrPause,
                Modifier.weight(1f),
                icon = icon,
                tone = if (move.isRunning) ButtonTone.Back else ButtonTone.Front
            )
            PaperIconButton(
                R.drawable.ic_flag,
                "Finish the walk",
                move::finish,
                size = 54.dp,
                container = Orime.sheet.line,
                enabled = move.canFinish
            )
        }
    }
}
