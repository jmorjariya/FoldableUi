package com.example.foldableui.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.foldAway
import com.example.foldableui.ui.paper.Creases
import com.example.foldableui.ui.paper.creased
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime

/** Where an action has got to. The control showing it is the same size in every phase. */
enum class ActionPhase { Idle, Working, Done }

/** How loudly a button speaks: the front of the sheet, its back, or a quiet tint of the ground. */
enum class ButtonTone { Front, Back, Quiet }

internal const val DISABLED_ALPHA = 0.45f

/** On a narrow page a label gets smaller, down to this, rather than losing its end. */
private val SMALLEST_LABEL = 10.sp

/**
 * The app's button. While [phase] is not Idle the label folds away and a loader, then a tick, takes
 * its place. The label always keeps its space, so neither the button nor its neighbours move.
 */
@Composable
fun PaperButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    phase: ActionPhase = ActionPhase.Idle,
    @DrawableRes icon: Int? = null,
    tone: ButtonTone = ButtonTone.Front,
    enabled: Boolean = true,
) {
    val sheet = Orime.sheet
    val (container, content) = when (tone) {
        ButtonTone.Front -> sheet.front to sheet.onFront
        ButtonTone.Back -> sheet.back to sheet.onBack
        ButtonTone.Quiet -> sheet.line to sheet.onGround
    }
    val paper = animateColorAsState(container, Motion.settle(), label = "paper")
    val ink by animateColorAsState(content, Motion.settle(), label = "ink")
    val strength by animateFloatAsState(if (enabled) 1f else DISABLED_ALPHA, Motion.settle(), label = "strength")
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(phase) {
        if (phase == ActionPhase.Done) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
    }
    Box(
        modifier = modifier
            .graphicsLayer { alpha = strength }
            .heightIn(min = 54.dp)
            .clickable(enabled = enabled && phase == ActionPhase.Idle, role = Role.Button, onClick = onClick)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                if (phase != ActionPhase.Idle) stateDescription = phase.name
            }
            .clip(ControlShape)
            .creased(Creases.Slant) { paper.value }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        val away = animateFloatAsState(if (phase == ActionPhase.Idle) 0f else 1f, Motion.crisp(), label = "label")
        ButtonLabel(text, icon, ink, Modifier.foldAway { away.value })
        ButtonProgress(phase, ink)
    }
}

@Composable
private fun ButtonLabel(text: String, @DrawableRes icon: Int?, color: Color, modifier: Modifier) {
    Row(modifier, Arrangement.spacedBy(9.dp), Alignment.CenterVertically) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, Modifier.size(21.dp), tint = color)
        val style = Orime.type.label
        val fit = TextAutoSize.StepBased(minFontSize = SMALLEST_LABEL, maxFontSize = style.fontSize)
        Text(text, color = color, autoSize = fit, softWrap = false, maxLines = 1, style = style)
    }
}

@Composable
private fun BoxScope.ButtonProgress(phase: ActionPhase, color: Color) {
    Box(Modifier.matchParentSize(), Alignment.Center) {
        val working by animateFloatAsState(if (phase == ActionPhase.Working) 1f else 0f, Motion.settle(), label = "loader")
        if (working > 0.01f) {
            FoldLoader(color, Modifier.graphicsLayer { alpha = working; scaleX = working; scaleY = working })
        }
        val done = animateFloatAsState(if (phase == ActionPhase.Done) 1f else 0f, Motion.settle(), label = "tick")
        Tick(color, { done.value })
    }
}
