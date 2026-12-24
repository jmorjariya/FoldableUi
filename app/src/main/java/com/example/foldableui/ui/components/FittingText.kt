package com.example.foldableui.ui.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

/** Letters never get smaller than this, and come this close to the largest size that fits. */
private val SmallestLetters = 10.dp
private val Precision = 0.5.dp

/**
 * Text that gets smaller rather than break a word in two or lose its end, where large letters meet a
 * narrow page. With enough room it looks like any other text.
 */
@Composable
fun FittingText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) = Text(
    text = text,
    modifier = modifier,
    color = color,
    autoSize = WholeWords(style.fontSize),
    textAlign = textAlign,
    softWrap = maxLines > 1,
    maxLines = maxLines,
    style = style,
)

/** Finds the largest size, up to [largest], at which every word stays whole and every line has room. */
@Immutable
private data class WholeWords(private val largest: TextUnit) : TextAutoSize {

    override fun TextAutoSizeLayoutScope.getFontSize(
        constraints: Constraints,
        text: AnnotatedString
    ): TextUnit {
        fun fits(size: TextUnit) = performLayout(constraints, text, size).fitsInto(constraints)
        if (fits(largest)) return largest
        var fitting = SmallestLetters.toPx()
        var tooLarge = largest.toPx()
        while (tooLarge - fitting > Precision.toPx()) {
            val between = (fitting + tooLarge) / 2
            if (fits(between.toSp())) fitting = between else tooLarge = between
        }
        return fitting.toSp()
    }
}

private fun TextLayoutResult.fitsInto(constraints: Constraints): Boolean =
    !multiParagraph.didExceedMaxLines &&
            multiParagraph.height <= constraints.maxHeight &&
            (0 until lineCount).all { getLineRight(it) - getLineLeft(it) <= constraints.maxWidth } &&
            (0 until lineCount - 1).none { layoutInput.text.isInsideWord(getLineEnd(it)) }

/** Times and amounts are words as well: a line may only end at a space or after a hyphen. */
private fun AnnotatedString.isInsideWord(at: Int): Boolean =
    at in 1 until length && !this[at - 1].isWhitespace() && !this[at].isWhitespace() && this[at - 1] !in "-/"
