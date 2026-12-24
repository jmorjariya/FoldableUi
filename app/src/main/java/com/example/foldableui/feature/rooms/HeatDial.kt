package com.example.foldableui.feature.rooms

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.ui.components.PaperIconButton
import com.example.foldableui.ui.components.RollingText
import com.example.foldableui.ui.components.detectTurning
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SheetColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val HALF_CIRCLE = PI.toFloat()
private val STEPS = HEAT.last - HEAT.first
private val DialHeight = 112.dp

/** Where the pennants hang, as a share of the dial's radius, and how long they are. */
private const val STRING = 0.72f
private const val PENNANT = 0.2f

/** A half circle of paper pennants, one for every degree, between a button for cooler and one for warmer. */
@Composable
internal fun HeatDial(heater: Heater?, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val sheet = Orime.sheet
    val degrees = heater?.degrees ?: HEAT.first
    val canHeat = heater != null
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.Bottom) {
        PaperIconButton(
            R.drawable.ic_remove,
            "Cooler",
            { onChange(degrees - 1) },
            container = sheet.line,
            enabled = canHeat && degrees > HEAT.first
        )
        Box(
            Modifier
                .weight(1f)
                .height(DialHeight)
                .turnedBy(heater, onChange),
            Alignment.BottomCenter
        ) {
            Pennants(heater, Modifier.fillMaxSize())
            if (heater == null) {
                Text("No heater here", color = sheet.onGroundSoft, style = Orime.type.label)
            } else {
                RollingText(
                    "$degrees°",
                    Orime.type.display,
                    color = if (heater.isOn) sheet.onGround else sheet.onGroundSoft
                )
            }
        }
        PaperIconButton(
            R.drawable.ic_add,
            "Warmer",
            { onChange(degrees + 1) },
            container = sheet.line,
            enabled = canHeat && degrees < HEAT.last
        )
    }
}

/** Lets a finger go around the dial, or point at a degree, and a screen reader set it by number. */
@Composable
private fun Modifier.turnedBy(heater: Heater?, onChange: (Int) -> Unit): Modifier {
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(heater?.degrees ?: HEAT.first)
    var held by remember { mutableFloatStateOf(0f) }
    val change by rememberUpdatedState { degrees: Int ->
        val next = degrees.coerceIn(HEAT)
        if (next != current) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        onChange(next)
    }
    val isOff = if (heater?.isOn == false) ", off" else ""
    val spoken = clearAndSetSemantics {
        contentDescription = "Temperature"
        stateDescription =
            if (heater == null) "No heater here" else "${heater.degrees} degrees$isOff"
        progressBarRangeInfo = ProgressBarRangeInfo(
            current.toFloat(),
            HEAT.first.toFloat()..HEAT.last.toFloat(),
            STEPS - 1
        )
        if (heater != null) setProgress { change(it.roundToInt()); true }
    }
    if (heater == null) return spoken
    return spoken
        .pointerInput(Unit) { detectTapGestures { change(degreesAt(it, size)) } }
        .pointerInput(Unit) {
            detectTurning(onHold = { if (it) held = current.toFloat() }, axis = ::axisOf) { angle ->
                held = (held + angle / HALF_CIRCLE * STEPS).coerceIn(
                    HEAT.first.toFloat(),
                    HEAT.last.toFloat()
                )
                change(held.roundToInt())
            }
        }
}

private fun axisOf(size: IntSize) = Offset(size.width / 2f, size.height.toFloat())

private fun degreesAt(place: Offset, size: IntSize): Int {
    val arm = place - axisOf(size)
    return HEAT.first + (atan2(-arm.y, -arm.x).coerceIn(
        0f,
        HALF_CIRCLE
    ) / HALF_CIRCLE * STEPS).roundToInt()
}

@Composable
private fun Pennants(heater: Heater?, modifier: Modifier) {
    val sheet = Orime.sheet
    val entrance = LocalEntrance.current
    val degrees by animateFloatAsState(
        (heater?.degrees ?: HEAT.first).toFloat(),
        Motion.settle(),
        label = "degrees"
    )
    val warmth by animateFloatAsState(
        if (heater?.isOn == true) 1f else 0f,
        Motion.settle(),
        label = "warmth"
    )
    val path = remember { Path() }
    Canvas(modifier) {
        val opened = Motion.Unfold.transform(entrance())
        repeat(STEPS + 1) { step ->
            val reached = (degrees - HEAT.first - step + 1f).coerceIn(0f, 1f) * opened
            val nearness = (1f - abs(degrees - HEAT.first - step)).coerceIn(0f, 1f) * opened
            drawPennant(path, step, reached * warmth, nearness, sheet)
        }
    }
}

/** A triangle folded down its middle. The one at the set temperature is longer than the others. */
private fun DrawScope.drawPennant(
    path: Path,
    step: Int,
    warmth: Float,
    nearness: Float,
    sheet: SheetColors
) {
    val radius = min(size.width / 2, size.height)
    val axis = Offset(center.x, size.height)
    val angle = HALF_CIRCLE * (step + 0.5f) / (STEPS + 1)
    val halfWidth = HALF_CIRCLE / (STEPS + 1) * 0.42f
    fun at(angle: Float, distance: Float) =
        axis - Offset(cos(angle), sin(angle)) * (distance * radius)

    val tip = at(angle, STRING + PENNANT * (1f + 0.4f * nearness))
    val seam = at(angle, STRING * cos(halfWidth))
    val color = lerp(sheet.line, sheet.front, warmth)
    listOf(
        -1 to lerp(color, Color.White, 0.16f),
        1 to lerp(color, sheet.shadow, 0.16f)
    ).forEach { (side, tone) ->
        val corner = at(angle + side * halfWidth, STRING)
        path.rewind()
        path.moveTo(tip.x, tip.y)
        path.lineTo(corner.x, corner.y)
        path.lineTo(seam.x, seam.y)
        path.close()
        drawPath(path, tone)
    }
}
