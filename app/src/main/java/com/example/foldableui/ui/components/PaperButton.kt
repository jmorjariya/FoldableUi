package com.example.foldableui.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.Creases
import com.example.foldableui.ui.paper.creased
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime

/** Where an action has got to. The control showing it is the same size in every phase. */
enum class ActionPhase { Idle, Working, Done }

/** How loudly a button speaks: the front of the sheet, its back, or a quiet tint of the ground. */
enum class ButtonTone { Front, Back, Quiet }

private const val DISABLED_ALPHA = 0.45f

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
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(phase) {
        if (phase == ActionPhase.Done) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
    }
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .heightIn(min = 54.dp)
            .clickable(enabled = enabled && phase == ActionPhase.Idle, role = Role.Button, onClick = onClick)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                if (phase != ActionPhase.Idle) stateDescription = phase.name
            }
            .clip(ControlShape)
            .creased(container)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        val away = animateFloatAsState(if (phase == ActionPhase.Idle) 0f else 1f, Motion.crisp(), label = "label")
        ButtonLabel(text, icon, content, Modifier.foldAway(away))
        ButtonProgress(phase, content)
    }
}

/** Folds content up and out of sight as [away] goes from 0 to 1, without giving up its space. */
private fun Modifier.foldAway(away: State<Float>) = graphicsLayer {
    alpha = 1f - away.value
    rotationX = 90f * away.value
    translationY = -size.height / 2 * away.value
}

@Composable
private fun ButtonLabel(text: String, @DrawableRes icon: Int?, color: Color, modifier: Modifier) {
    Row(modifier, Arrangement.spacedBy(9.dp), Alignment.CenterVertically) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, Modifier.size(21.dp), tint = color)
        Text(text, style = Orime.type.label, color = color, maxLines = 1)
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
        Tick(color, done)
    }
}

/** A tick drawn in one stroke as [drawn] goes from 0 to 1. */
@Composable
private fun Tick(color: Color, drawn: State<Float>) {
    Canvas(Modifier.size(24.dp)) {
        if (drawn.value <= 0.01f) return@Canvas
        val whole = Path().apply {
            moveTo(size.width * 0.18f, size.height * 0.54f)
            lineTo(size.width * 0.41f, size.height * 0.76f)
            lineTo(size.width * 0.84f, size.height * 0.27f)
        }
        val measure = PathMeasure().apply { setPath(whole, forceClosed = false) }
        val visible = Path()
        measure.getSegment(0f, measure.length * drawn.value.coerceAtMost(1f), visible, startWithMoveTo = true)
        drawPath(visible, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
