package com.example.foldableui.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainWidth
import com.example.foldableui.ui.motion.Motion
import kotlin.math.roundToInt

/**
 * A number whose digits roll to their next value. For a running clock set [isClock]: every digit then
 * has a cell as wide as the widest one, so the time does not fidget while it runs.
 */
@Composable
fun RollingText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    isClock: Boolean = false,
) {
    val cell = if (isClock) Modifier.width(widestDigit(style)) else Modifier
    Row(modifier
        .clearAndSetSemantics { this.text = AnnotatedString(text) }
        .shrinkToWidth()) {
        text.forEachIndexed { index, char ->
            // Keyed from the right, so units stay units when a number gains a digit.
            key(text.length - index) {
                if (char.isDigit()) RollingDigit(char, style, color, cell) else Glyph(
                    char,
                    style,
                    color
                )
            }
        }
    }
}

/** Makes a line that is too long for its page smaller as a whole. It keeps its height, so nothing moves as digits come and go. */
private fun Modifier.shrinkToWidth(): Modifier = layout { measurable, constraints ->
    val line = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
    val scale = (constraints.maxWidth / line.width.coerceAtLeast(1).toFloat()).coerceAtMost(1f)
    layout(constraints.constrainWidth((line.width * scale).roundToInt()), line.height) {
        line.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0.5f)
        }
    }
}

@Composable
private fun widestDigit(style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(style, density) {
        with(density) {
            ('0'..'9').maxOf { measurer.measure(it.toString(), style).size.width }.toDp()
        }
    }
}

@Composable
private fun RollingDigit(digit: Char, style: TextStyle, color: Color, modifier: Modifier) {
    AnimatedContent(
        targetState = digit,
        modifier = modifier,
        transitionSpec = { roll() },
        contentAlignment = Alignment.Center,
        label = "digit",
    ) { Glyph(it, style, color) }
}

/** Larger digits arrive from below, smaller ones from above, like a counter. */
private fun AnimatedContentTransitionScope<Char>.roll(): ContentTransform {
    val direction = if (targetState > initialState) 1 else -1
    val enter =
        slideInVertically(Motion.settle()) { it * direction * 2 / 3 } + fadeIn(Motion.settle())
    val exit =
        slideOutVertically(Motion.settle()) { -it * direction * 2 / 3 } + fadeOut(Motion.settle())
    return enter togetherWith exit using SizeTransform(clip = false)
}

@Composable
private fun Glyph(char: Char, style: TextStyle, color: Color) =
    Text(char.toString(), style = style, color = color, softWrap = false, maxLines = 1)
