package com.example.foldableui.app

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.components.DogEarShape
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.PageTitle
import com.example.foldableui.ui.components.drawEar
import com.example.foldableui.ui.components.isPageFullWidth
import com.example.foldableui.ui.fold.PageMargin
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.entranceProgress
import com.example.foldableui.ui.paper.Creases
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.paper.creased
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SmallRadius
import com.example.foldableui.ui.theme.colors
import kotlin.math.absoluteValue

private val SwatchGap = 12.dp
private val WidestGap = 34.dp
private val CaptionHeight = 26.dp

/** Room around the grid for the ring that marks the current sheet. */
private val RingReach = 6.dp
private val SmallestSwatch = 56.dp
private const val FIGURE_SHARE = 0.62f

/** The twelve sheets as swatches. [position] is the sheet the large page currently shows. */
@Composable
internal fun SwatchPage(position: () -> Float, onOpen: (Destination) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .pagePadding(horizontal = PageMargin - RingReach, vertical = 10.dp)
    ) {
        if (!isPageFullWidth) {
            PageTitle(
                Destination.Pack.title,
                Destination.Pack.blurb,
                Modifier.padding(horizontal = RingReach, vertical = 10.dp)
            )
        }
        BoxWithConstraints(Modifier
            .weight(1f)
            .fillMaxWidth()) {
            Swatches(
                room = DpSize(maxWidth - RingReach * 2, maxHeight - RingReach * 2),
                position,
                onOpen
            )
        }
    }
}

@Composable
private fun Swatches(room: DpSize, position: () -> Float, onOpen: (Destination) -> Unit) {
    val sheets = Destination.packed
    val columns = columnsFor(room, sheets.size)
    val side = swatchSide(room, sheets.size, columns).coerceAtLeast(SmallestSwatch)
    DealtGrid(
        columns,
        room.height,
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(RingReach)
    ) {
        sheets.forEachIndexed { index, destination ->
            Swatch(
                destination,
                side,
                closeness = { 1f - (position() - index).absoluteValue }) { onOpen(destination) }
        }
    }
}

/** The number of columns that lets [count] square swatches, captions included, be as large as possible. */
internal fun columnsFor(room: DpSize, count: Int): Int =
    (3..6).maxBy { swatchSide(room, count, it) }

private fun swatchSide(room: DpSize, count: Int, columns: Int): Dp {
    val rows = rowsFor(count, columns)
    val byWidth = (room.width - SwatchGap * (columns - 1)) / columns
    val byHeight = (room.height - SwatchGap * (rows - 1)) / rows - CaptionHeight
    return minOf(byWidth, byHeight)
}

private fun rowsFor(count: Int, columns: Int) = (count + columns - 1) / columns

private const val DEAL_DEGREES = 26f

/**
 * Lays swatches out in a grid, its rows spread to fill [height] when there is room, and deals them
 * out from a pile in the middle when the screen enters.
 */
@Composable
private fun DealtGrid(
    columns: Int,
    height: Dp,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    val clock = LocalEntrance.current
    Layout(content, modifier) { measurables, constraints ->
        val gap = SwatchGap.roundToPx()
        val cell = (constraints.maxWidth - gap * (columns - 1)) / columns
        val swatches = measurables.map { it.measure(Constraints(maxWidth = cell)) }
        val rows = rowsFor(swatches.size, columns)
        val tallest = swatches.maxOf(Placeable::height)
        val spare = (height.roundToPx() - tallest * rows) / (rows - 1).coerceAtLeast(1)
        val rowHeight = tallest + spare.coerceIn(gap, WidestGap.roundToPx())
        val total = rowHeight * rows - (rowHeight - tallest)
        val pile = Offset(constraints.maxWidth / 2f, minOf(total, height.roundToPx()) / 2f)
        layout(constraints.maxWidth, total) {
            swatches.forEachIndexed { index, swatch ->
                val x = index % columns * (cell + gap) + (cell - swatch.width) / 2
                val y = index / columns * rowHeight
                swatch.placeWithLayer(x, y) {
                    val away = 1f - entranceProgress(clock(), index)
                    translationX = (pile.x - x - swatch.width / 2f) * away
                    translationY = (pile.y - y - swatch.height / 2f) * away
                    rotationZ = DEAL_DEGREES * away * if (index % 2 == 0) 1f else -1f
                    alpha = ((1f - away) * 3f).coerceAtMost(1f)
                }
            }
        }
    }
}

@Composable
private fun Swatch(
    destination: Destination,
    side: Dp,
    closeness: () -> Float,
    onClick: () -> Unit
) {
    val dark = Orime.paper.isDark
    val colors = remember(destination, dark) { destination.sheet.colors(dark) }
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val ear = animateDpAsState(side * if (isPressed) 0.42f else 0.2f, Motion.crisp(), label = "ear")
    Column(
        Modifier
            .clickable(
                interactions,
                LocalIndication.current,
                role = Role.Button,
                onClickLabel = "Open",
                onClick = onClick
            )
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(side)
                .drawBehind { drawMarker(colors.front, closeness()) }
                .graphicsLayer {
                    shape = DogEarShape(SmallRadius, ear.value)
                    clip = true
                }
                .drawWithContent {
                    drawContent()
                    drawEar(ear.value.toPx(), colors.back)
                }
                .creased(colors.front, Creases.Quarters, strength = 0.7f),
            Alignment.Center,
        ) {
            FoldedPaper(destination.figure, Modifier.size(side * FIGURE_SHARE), colors.turnedOver())
        }
        FittingText(
            text = destination.title,
            style = Orime.type.small,
            modifier = Modifier
                .height(CaptionHeight)
                .fillMaxWidth()
                .wrapContentHeight(Alignment.Bottom),
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

private fun DrawScope.drawMarker(color: Color, closeness: Float) {
    if (closeness <= 0f) return
    val stroke = 2.5.dp.toPx()
    val reach = 3.dp.toPx() + stroke / 2
    drawRoundRect(
        color = color,
        topLeft = Offset(-reach, -reach),
        size = Size(size.width + 2 * reach, size.height + 2 * reach),
        cornerRadius = CornerRadius((SmallRadius + 4.dp).toPx()),
        style = Stroke(stroke),
        alpha = closeness,
    )
}
