package com.example.foldableui.testing

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.text.TextLayoutResult

/** How every text on the screen has been laid out. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.textLayouts(): List<TextLayoutResult> =
    onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .mapNotNull { node ->
            buildList { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(this) }.firstOrNull()
        }

val TextLayoutResult.content: String get() = layoutInput.text.text

/** Not `hasVisualOverflow`: that is also true for any text narrower than the space it was offered. */
fun TextLayoutResult.isCutOff(): Boolean =
    multiParagraph.didExceedMaxLines ||
        multiParagraph.height > size.height + 1f ||
        (0 until lineCount).any { isLineEllipsized(it) || getLineRight(it) - getLineLeft(it) > size.width + 1f }

/** Words, and also times and amounts: a line may only end at a space or after a hyphen. */
fun TextLayoutResult.breaksAWord(): Boolean =
    (0 until lineCount - 1).map(::getLineEnd).any {
        it in 1 until content.length && !content[it - 1].isWhitespace() && !content[it].isWhitespace() && content[it - 1] !in "-/"
    }
