package com.example.foldableui.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One text in a space that would fit any of [texts]. Swapping it for another moves nothing around it,
 * and rows that share the same [texts] line up in columns, however large the letters are.
 */
@Composable
fun RoomFor(
    texts: Collection<String>,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier) {
        texts.forEach { FittingText(it, style, Modifier.onlyRoom(), maxLines = maxLines) }
        content()
    }
}

/** Takes up its place in the layout, but can be neither seen nor heard. */
fun Modifier.onlyRoom(): Modifier = drawWithContent {}.clearAndSetSemantics {}

/** The width of a column of times, whatever the time and however large the letters, so what follows it lines up. */
val clockWidth: Dp
    @Composable get() = 50.dp * LocalDensity.current.fontScale
