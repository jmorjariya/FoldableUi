package com.example.foldableui.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime

/**
 * Counts up and down by [step] within [range]. The number sits between the buttons in a space that would fit
 * the [widest] one, however large the letters are.
 */
@Composable
fun PaperStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    label: String,
    modifier: Modifier = Modifier,
    step: Int = 1,
    valueWidth: Dp = 44.dp,
    widest: String = range.last.toString(),
    format: (Int) -> String = Int::toString,
) {
    val haptics = LocalHapticFeedback.current
    val name = label.lowercase()
    fun change(by: Int) {
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onValueChange((value + by).coerceIn(range))
    }
    Row(
        modifier
            .clip(ControlShape)
            .background(Orime.sheet.line),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PaperIconButton(
            R.drawable.ic_remove,
            "Decrease $name",
            { change(-step) },
            enabled = value > range.first
        )
        Box(Modifier.widthIn(min = valueWidth), Alignment.Center) {
            Box(Modifier.onlyRoom()) { RollingText(widest, Orime.type.heading) }
            RollingText(format(value), Orime.type.heading)
        }
        PaperIconButton(
            R.drawable.ic_add,
            "Increase $name",
            { change(step) },
            enabled = value < range.last
        )
    }
}
