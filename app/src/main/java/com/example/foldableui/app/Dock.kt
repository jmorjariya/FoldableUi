package com.example.foldableui.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foldableui.ui.components.CapFontScale
import com.example.foldableui.ui.components.paperShadow
import com.example.foldableui.ui.fold.DockGap
import com.example.foldableui.ui.fold.DockHeight
import com.example.foldableui.ui.fold.DockSide
import com.example.foldableui.ui.fold.FoldEnvironment
import com.example.foldableui.ui.fold.PageInsets
import com.example.foldableui.ui.fold.RailWidth
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.fold.glide
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.DyedFigure
import com.example.foldableui.ui.theme.CardShape
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime
import kotlin.math.roundToInt

private val RailTabHeight = 70.dp
private val DockMaxWidth = 460.dp
private const val MAX_LABEL_SCALE = 1.25f

/**
 * The strip of paper that leads to every screen. It lies along the bottom of a phone or tabletop,
 * and swings round to stand beside the pages when the device opens flat. Where those are narrow it
 * stays at the bottom, under the first of them, so that no tab ever lies on the crease.
 */
@Composable
fun Dock(
    current: Destination,
    fold: FoldEnvironment,
    insets: PageInsets,
    onOpen: (Destination) -> Unit
) {
    val isRail = fold.dock == DockSide.Start
    val spread = fold.spread
    val page =
        if (spread is Spread.Facing && !isRail) Modifier.width(spread.first) else Modifier.fillMaxWidth()
    val clear = if (isRail) insets.copy(end = 0.dp) else PageInsets(bottom = insets.bottom)
    LookaheadScope {
        Box(page.fillMaxHeight()) {
            AnimatedVisibility(
                visible = !current.isImmersive,
                modifier = Modifier
                    .align(if (isRail) Alignment.CenterStart else Alignment.BottomCenter)
                    .padding(clear.start, clear.top, clear.end, clear.bottom),
                enter = if (isRail) slideInHorizontally(Motion.settle()) { -it * 2 } else slideInVertically(
                    Motion.settle()
                ) { it * 2 },
                exit = if (isRail) slideOutHorizontally(Motion.settle()) { -it * 2 } else slideOutVertically(
                    Motion.settle()
                ) { it * 2 },
            ) {
                val strip =
                    if (isRail) Modifier.width(RailWidth) else Modifier
                        .widthIn(max = DockMaxWidth)
                        .fillMaxWidth()
                DockStrip(
                    current,
                    isRail,
                    onOpen,
                    this@LookaheadScope,
                    strip
                        .padding(DockGap)
                        .glide(this@LookaheadScope)
                )
            }
        }
    }
}

@Composable
private fun DockStrip(
    current: Destination,
    isRail: Boolean,
    onOpen: (Destination) -> Unit,
    scope: LookaheadScope,
    modifier: Modifier,
) {
    val active = if (current in Destination.docked) current else Destination.Pack
    val position = animateFloatAsState(
        Destination.docked.indexOf(active).toFloat(),
        Motion.settle(),
        label = "slip"
    )
    Layout(
        content = {
            Box(
                Modifier
                    .layoutId(SLIP)
                    .padding(5.dp)
                    .clip(ControlShape)
                    .background(Orime.sheet.line)
            )
            Destination.docked.forEach { destination ->
                DockTab(
                    destination,
                    destination == active,
                    current,
                    { onOpen(destination) },
                    Modifier.glide(scope)
                )
            }
        },
        modifier = modifier
            .paperShadow()
            .clip(CardShape)
            .background(Orime.sheet.raised)
            .selectableGroup(),
    ) { measurables, constraints ->
        val count = Destination.docked.size
        val width = if (isRail) constraints.maxWidth else constraints.maxWidth / count
        val height = if (isRail) minOf(
            RailTabHeight.roundToPx(),
            constraints.maxHeight / count
        ) else DockHeight.roundToPx()
        val cells = measurables.map { it.measure(Constraints.fixed(width, height)) }
        layout(if (isRail) width else width * count, if (isRail) height * count else height) {
            fun place(index: Float) =
                if (isRail) 0 to (height * index).roundToInt() else (width * index).roundToInt() to 0
            place(position.value).let { (x, y) -> cells.first().place(x, y) }
            cells.drop(1).forEachIndexed { index, cell ->
                place(index.toFloat()).let { (x, y) ->
                    cell.place(
                        x,
                        y
                    )
                }
            }
        }
    }
}

private const val SLIP = "slip"

@Composable
private fun DockTab(
    destination: Destination,
    isActive: Boolean,
    current: Destination,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val sheet = Orime.sheet
    val ink by animateColorAsState(
        if (isActive) sheet.onGround else sheet.onGroundSoft,
        Motion.settle(),
        label = "ink"
    )
    Column(
        modifier = modifier.selectable(isActive, role = Role.Tab, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (destination == Destination.Pack) {
            PackFigure(isActive, current.sheet, Modifier.size(30.dp))
        } else {
            DyedFigure(destination.figure, destination.sheet, isActive, Modifier.size(30.dp))
        }
        CapFontScale(MAX_LABEL_SCALE) {
            Text(
                destination.title,
                color = ink,
                style = Orime.type.small.copy(fontSize = 11.5.sp),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
