package com.example.foldableui.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SheetColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

private val TrackSize = DpSize(56.dp, 32.dp)

/** A switch with a paper flap hinged in the middle. Turning it on folds the flap over to the other side. */
@Composable
fun FlapSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val sheet = Orime.sheet
    val haptics = LocalHapticFeedback.current
    val turn = animateFloatAsState(if (checked) 1f else 0f, Motion.settle(), label = "flap")
    Box(
        modifier = modifier
            .size(width = 64.dp, height = 48.dp)
            .toggleable(checked, enabled = enabled, role = Role.Switch) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onCheckedChange(it)
            }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier
            .size(TrackSize)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)) {
            drawSwitch(
                turn.value.coerceIn(0f, 1f),
                sheet
            )
        }
    }
}

private fun DrawScope.drawSwitch(turn: Float, sheet: SheetColors) {
    val radius = 10.dp.toPx()
    drawRoundRect(lerp(sheet.line, sheet.front, turn), cornerRadius = CornerRadius(radius))
    val inset = 3.dp.toPx()
    val reach = (size.width / 2 - inset) * cos(turn * PI).toFloat()
    val standing = 1f - abs(cos(turn * PI)).toFloat()
    val face = lerp(
        if (sheet.isDark) sheet.onGroundSoft else Color.White,
        sheet.back,
        if (turn > 0.5f) 1f else 0f
    )
    drawFlap(reach, inset, radius - inset / 2, lerp(face, Color.Black, 0.25f * standing))
    drawLine(
        color = Color.Black.copy(alpha = 0.16f),
        start = Offset(size.width / 2, inset),
        end = Offset(size.width / 2, size.height - inset),
        strokeWidth = 1.dp.toPx(),
    )
}

/** The flap reaches left of the hinge when [reach] is positive and right of it when negative. */
private fun DrawScope.drawFlap(reach: Float, inset: Float, radius: Float, color: Color) {
    val hinge = size.width / 2
    val outer = CornerRadius(minOf(radius, abs(reach)))
    val bounds =
        Rect(Offset(minOf(hinge, hinge - reach), inset), Size(abs(reach), size.height - 2 * inset))
    val shape = if (reach > 0) {
        RoundRect(bounds, topLeft = outer, bottomLeft = outer)
    } else {
        RoundRect(bounds, topRight = outer, bottomRight = outer)
    }
    drawPath(Path().apply { addRoundRect(shape) }, color)
}
