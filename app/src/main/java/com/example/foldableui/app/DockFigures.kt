package com.example.foldableui.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.Sheet
import com.example.foldableui.ui.theme.colors
import com.example.foldableui.ui.theme.undyed

private const val FAN_DEGREES = 17f
private const val RESTING_FAN = 0.55f

/** Three sheets held like a hand of cards, the front one in the colour of the open screen. */
@Composable
internal fun PackFigure(isActive: Boolean, sheet: Sheet, modifier: Modifier = Modifier) {
    val paper = Orime.paper
    val open by animateFloatAsState(
        if (isActive) 1f else 0f,
        spring(dampingRatio = 0.55f, stiffness = 260f),
        label = "fan"
    )
    val dyed = listOf(Sheet.Cerulean, Sheet.Marigold, sheet).map { it.colors(paper.isDark) }
    Canvas(modifier) {
        val fan = FAN_DEGREES * (RESTING_FAN + (1f - RESTING_FAN) * open)
        dyed.forEachIndexed { index, colors ->
            val plain = colors.undyed(paper).facet(0.5f - index * 0.5f, 0f)
            val color = lerp(plain, colors.front, open.coerceIn(0f, 1f))
            rotate(
                fan * (1 - index),
                pivot = Offset(size.width / 2, size.height)
            ) { drawSheet(color) }
        }
    }
}

private fun DrawScope.drawSheet(color: Color) {
    val side = size.minDimension * 0.66f
    val topLeft = Offset((size.width - side) / 2, size.height * 0.18f)
    drawRoundRect(color, topLeft, Size(side, side), CornerRadius(3.dp.toPx()))
    drawRect(Color.White, topLeft, Size(side / 2, side), alpha = 0.16f)
}
