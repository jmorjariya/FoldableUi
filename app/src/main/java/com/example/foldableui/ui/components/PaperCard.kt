package com.example.foldableui.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.CardRadius
import com.example.foldableui.ui.theme.CardShape
import com.example.foldableui.ui.theme.Orime

private val CardPadding = PaddingValues(18.dp)
private val RestingEar = 24.dp
private val PressedEar = 38.dp
private const val SHADOW_LIGHT = 0.1f
private const val SHADOW_DARK = 0.45f

/** The soft shadow of paper lying on the desk, tinted with the sheet's own ink. */
@Composable
fun Modifier.paperShadow(shape: Shape = CardShape): Modifier {
    val sheet = Orime.sheet
    val color =
        if (sheet.isDark) Color.Black.copy(alpha = SHADOW_DARK) else sheet.deep.copy(alpha = SHADOW_LIGHT)
    return dropShadow(shape, Shadow(radius = 20.dp, color = color, offset = DpOffset(0.dp, 7.dp)))
}

/** A sheet of paper that only holds content. */
@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    color: Color = Orime.sheet.raised,
    contentColor: Color = Orime.sheet.onGround,
    contentPadding: PaddingValues = CardPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Column(
            modifier = modifier
                .paperShadow()
                .clip(CardShape)
                .background(color)
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * A sheet that opens something. Its folded corner says so, and peels further back while pressed.
 * [background] paints the paper itself.
 */
@Composable
fun OpenableCard(
    onClick: () -> Unit,
    onClickLabel: String,
    modifier: Modifier = Modifier,
    color: Color = Orime.sheet.raised,
    contentColor: Color = Orime.sheet.onGround,
    earColor: Color = Orime.sheet.back,
    contentPadding: PaddingValues = CardPadding,
    background: Modifier = Modifier.drawBehind { drawRect(color) },
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val ear =
        animateDpAsState(if (isPressed) PressedEar else RestingEar, Motion.crisp(), label = "ear")
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Column(
            modifier = modifier
                .paperShadow()
                .clickable(
                    interactions,
                    LocalIndication.current,
                    onClickLabel = onClickLabel,
                    role = Role.Button,
                    onClick = onClick
                )
                .graphicsLayer {
                    shape = DogEarShape(CardRadius, ear.value)
                    clip = true
                }
                .drawWithContent {
                    drawContent()
                    drawEar(ear.value.toPx(), earColor)
                }
                .then(background)
                .padding(contentPadding),
            content = content,
        )
    }
}
