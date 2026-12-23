package com.example.foldableui.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle

/**
 * One text in a space that would fit any of [texts]. Swapping it for another moves nothing around it,
 * and rows that share the same [texts] line up in columns, however large the letters are.
 */
@Composable
fun RoomFor(texts: Collection<String>, style: TextStyle, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier) {
        texts.forEach { Text(it, Modifier.drawWithContent {}.clearAndSetSemantics {}, style = style) }
        content()
    }
}
