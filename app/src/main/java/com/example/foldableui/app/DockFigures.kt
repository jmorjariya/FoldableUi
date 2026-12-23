package com.example.foldableui.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.paper.PACKED
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.Sheet
import com.example.foldableui.ui.theme.colors
import com.example.foldableui.ui.theme.lerp
import com.example.foldableui.ui.theme.undyed

/** A figure in plain paper that takes on its colour, and folds itself afresh, when its screen opens. */
@Composable
internal fun DockFigure(destination: Destination, isActive: Boolean, modifier: Modifier = Modifier) {
    val paper = Orime.paper
    val dyed = remember(paper) { destination.sheet.colors(paper.isDark) }
    val plain = remember(paper) { dyed.undyed(paper) }
    val dye by animateFloatAsState(if (isActive) 1f else 0f, Motion.settle(), label = "dye")
    val fold = rememberRefold(isActive)
    FoldedPaper(destination.figure, modifier, colors = lerp(plain, dyed, dye)) { fold.value }
}

/** Closes the figure into a packet and opens it again each time [isActive] becomes true after the first frame. */
@Composable
private fun rememberRefold(isActive: Boolean): Animatable<Float, *> {
    val fold = remember { Animatable(1f) }
    var wasActive by remember { mutableStateOf(isActive) }
    LaunchedEffect(isActive) {
        if (isActive && !wasActive) {
            fold.snapTo(PACKED)
            fold.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 220f))
        }
        wasActive = isActive
    }
    return fold
}

private const val FAN_DEGREES = 17f
private const val RESTING_FAN = 0.55f

/** Three sheets held like a hand of cards, the front one in the colour of the open screen. */
@Composable
internal fun PackFigure(isActive: Boolean, sheet: Sheet, modifier: Modifier = Modifier) {
    val paper = Orime.paper
    val open by animateFloatAsState(if (isActive) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 260f), label = "fan")
    val dyed = listOf(Sheet.Cerulean, Sheet.Marigold, sheet).map { it.colors(paper.isDark) }
    Canvas(modifier) {
        val fan = FAN_DEGREES * (RESTING_FAN + (1f - RESTING_FAN) * open)
        dyed.forEachIndexed { index, colors ->
            val plain = colors.undyed(paper).facet(0.5f - index * 0.5f, 0f)
            val color = lerp(plain, colors.front, open.coerceIn(0f, 1f))
            rotate(fan * (1 - index), pivot = Offset(size.width / 2, size.height)) { drawSheet(color) }
        }
    }
}

private fun DrawScope.drawSheet(color: Color) {
    val side = size.minDimension * 0.66f
    val topLeft = Offset((size.width - side) / 2, size.height * 0.18f)
    drawRoundRect(color, topLeft, Size(side, side), CornerRadius(3.dp.toPx()))
    drawRect(Color.White, topLeft, Size(side / 2, side), alpha = 0.16f)
}
