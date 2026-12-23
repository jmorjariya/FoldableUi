package com.example.foldableui.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SheetColors
import kotlin.math.exp
import kotlin.math.roundToInt

private const val PLEATS = 30
private const val CLOSED_HEIGHT = 0.34f
private const val OPEN_HEIGHT = 0.62f
private const val LIFT = 0.34f

/** How far, as a share of the track, the paper lifts either side of the finger. */
private const val LIFT_REACH = 0.075f

/**
 * A slider made of pleated paper. Pleats behind the thumb are open and coloured, the rest are
 * folded, and they rise around the finger while it drags. [pleatHeight] shapes them, for waveforms.
 */
@Composable
fun PleatSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    valueText: String = "${(value * 100).roundToInt()} percent",
    pleats: Int = PLEATS,
    pleatHeight: (Int) -> Float = { 1f },
) {
    val sheet = Orime.sheet
    val haptics = LocalHapticFeedback.current
    var isHeld by remember { mutableStateOf(false) }
    val lift by animateFloatAsState(if (isHeld) 1f else 0f, Motion.settle(), label = "lift")
    val move by rememberUpdatedState { next: Float ->
        val target = next.coerceIn(0f, 1f)
        if ((target * pleats).toInt() != (value * pleats).toInt()) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
        onValueChange(target)
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(Unit) { detectTapGestures { move(it.x / size.width) } }
            .pointerInput(Unit) { detectSlide(onHold = { isHeld = it }, onMove = { move(it) }) }
            .progressSemantics(value)
            .semantics {
                contentDescription = label
                stateDescription = valueText
                setProgress { move(it); true }
            },
    ) {
        repeat(pleats) { drawPleat(it, pleats, value, lift, pleatHeight(it), sheet) }
        drawThumb(value, lift, sheet.onGround)
    }
}

private suspend fun PointerInputScope.detectSlide(onHold: (Boolean) -> Unit, onMove: (Float) -> Unit) =
    detectHorizontalDragGestures(
        onDragStart = { onHold(true) },
        onDragEnd = { onHold(false) },
        onDragCancel = { onHold(false) },
    ) { change, _ ->
        change.consume()
        onMove(change.position.x / size.width)
    }

private fun DrawScope.drawPleat(index: Int, count: Int, value: Float, lift: Float, shape: Float, sheet: SheetColors) {
    val width = size.width / count
    val open = (value * count - index).coerceIn(0f, 1f)
    val distance = ((index + 0.5f) / count - value) / LIFT_REACH
    val rise = LIFT * lift * exp(-distance * distance / 2)
    val height = size.height * (CLOSED_HEIGHT + (OPEN_HEIGHT - CLOSED_HEIGHT) * open) * shape + size.height * rise
    val color = lerp(sheet.line, sheet.front, open)
    val gap = width * 0.12f
    val half = Size((width - gap) / 2, height.coerceAtMost(size.height))
    val left = index * width + gap / 2
    val top = (size.height - half.height) / 2
    drawRect(lerp(color, Color.White, 0.18f), Offset(left, top), half)
    drawRect(lerp(color, Color.Black, 0.1f), Offset(left + half.width, top), half)
}

private fun DrawScope.drawThumb(value: Float, lift: Float, color: Color) {
    val width = (5 + 2 * lift).dp.toPx()
    val height = size.height * (0.78f + 0.22f * lift)
    val x = (value * size.width - width / 2).coerceIn(0f, size.width - width)
    drawRoundRect(color, Offset(x, (size.height - height) / 2), Size(width, height), CornerRadius(width / 2))
}
