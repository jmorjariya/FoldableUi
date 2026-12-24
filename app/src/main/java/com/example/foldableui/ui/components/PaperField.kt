package com.example.foldableui.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hintText
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SmallShape

/**
 * Paper to write on. The crease under it opens out from the middle while it is being written on.
 * It is always [lines] tall and scrolls inside, so writing more never pushes anything around.
 */
@Composable
fun PaperField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    lines: Int = 1,
    isLocked: Boolean = false
) {
    val sheet = Orime.sheet
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val crease = animateFloatAsState(if (isFocused) 1f else 0f, Motion.settle(), label = "crease")
    BasicTextField(
        state = state,
        readOnly = isLocked,
        modifier = modifier.semantics { hintText = label },
        textStyle = Orime.type.body.copy(color = sheet.onGround),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        lineLimits = if (lines == 1) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(
            lines,
            lines
        ),
        cursorBrush = SolidColor(sheet.mark),
        interactionSource = interactions,
        decorator = { field ->
            Box(
                Modifier
                    .clip(SmallShape)
                    .background(sheet.raised)
                    .drawWithContent {
                        drawContent()
                        val y = size.height - 1.dp.toPx()
                        drawLine(sheet.line, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
                        val reach = size.width / 2 * crease.value
                        drawLine(
                            sheet.mark,
                            Offset(center.x - reach, y),
                            Offset(center.x + reach, y),
                            2.dp.toPx()
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                if (state.text.isEmpty()) Text(
                    label,
                    Modifier.clearAndSetSemantics {},
                    sheet.onGroundSoft,
                    style = Orime.type.body
                )
                field()
            }
        },
    )
}
