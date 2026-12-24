package com.example.foldableui.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime

/** How much of the button its icon fills. */
private const val ICON_SHARE = 0.5f
private const val HALF_TURN = 180f
private const val DISABLED = 0.38f

@Composable
fun PaperIconButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    container: Color = Color.Transparent,
    tint: Color = LocalContentColor.current,
    enabled: Boolean = true,
) {
    val interactions = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .alpha(if (enabled) 1f else DISABLED)
            .clickable(
                interactions,
                LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = label }
            .clip(ControlShape)
            .background(interactions.pressedTint(container)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            Modifier.size(size * ICON_SHARE),
            tint = tint
        )
    }
}

/** Bare icons sit on nothing, so a slip of paper appears under them while they are pressed. */
@Composable
private fun InteractionSource.pressedTint(resting: Color): Color {
    val isPressed by collectIsPressedAsState()
    val target = if (isPressed && resting == Color.Transparent) Orime.sheet.line else resting
    return animateColorAsState(target, Motion.settle(), label = "slip").value
}

/** An icon with a second face. Turning it on flips the paper over instead of swapping the picture. */
@Composable
fun PaperIconToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    @DrawableRes icon: Int,
    @DrawableRes checkedIcon: Int,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    container: Color = Color.Transparent,
    tint: Color = LocalContentColor.current,
    checkedTint: Color = Orime.sheet.mark,
) {
    val haptics = LocalHapticFeedback.current
    val turn = animateFloatAsState(if (checked) HALF_TURN else 0f, Motion.settle(), label = "turn")
    val showsBack by remember { derivedStateOf { turn.value > HALF_TURN / 2 } }
    val color by animateColorAsState(
        if (checked) checkedTint else tint,
        Motion.settle(),
        label = "tint"
    )
    val interactions = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .toggleable(checked, interactions, LocalIndication.current, role = Role.Checkbox) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onCheckedChange(it)
            }
            .semantics { contentDescription = label }
            .clip(ControlShape)
            .background(interactions.pressedTint(container)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(if (showsBack) checkedIcon else icon),
            contentDescription = null,
            modifier = Modifier
                .size(size * ICON_SHARE)
                .graphicsLayer {
                    rotationY = if (showsBack) turn.value - HALF_TURN else turn.value
                },
            tint = color,
        )
    }
}
