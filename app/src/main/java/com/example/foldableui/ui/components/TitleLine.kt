package com.example.foldableui.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.example.foldableui.ui.theme.Orime

/** A title at one end of a line and a detail at the other. Letters too large for that get a line for each. */
@Composable
fun TitleLine(
    title: String,
    detail: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    detailColor: Color = LocalContentColor.current,
) {
    FlowRow(modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        FittingText(title, style, Modifier.alignByBaseline())
        FittingText(detail, Orime.type.label, Modifier.alignByBaseline(), detailColor)
    }
}
