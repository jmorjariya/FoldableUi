package com.example.foldableui.feature.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.PaperIconButton
import com.example.foldableui.ui.components.PleatSlider
import com.example.foldableui.ui.components.RollingText
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.theme.Orime
import kotlin.math.roundToInt

private const val PLEATS = 30
private const val WIDE_PLEATS = 64

/** Controls lie beside the book, never on it, so nothing moves while its pages do. */
@Composable
internal fun ReaderControls(
    state: ReaderState,
    book: TypesetBook,
    opening: Opening,
    frame: BookFrame,
    onBack: () -> Unit,
    onContents: () -> Unit,
) {
    val pages = book.pages(opening.chapter)
    val current = book.pages(opening).first()?.number ?: 1
    val back = @Composable { PaperIconButton(R.drawable.ic_arrow_back, "Back", onBack) }
    val contents = @Composable { PaperIconButton(R.drawable.ic_toc, "Contents", onContents) }
    val pageCount = "Page $current of ${pages.size}"
    val pleats = if (hasWidePages) WIDE_PLEATS else PLEATS
    val slider: @Composable RowScope.() -> Unit = {
        PleatSlider(
            value = if (pages.size > 1) (current - 1) / (pages.size - 1f) else 0f,
            onValueChange = { state.open(pages[(it * (pages.size - 1)).roundToInt()].place) },
            label = "Page in this chapter",
            modifier = Modifier.weight(1f),
            valueText = pageCount,
            pleats = pleats,
        )
    }
    if (frame.isFacing && frame.second != null) {
        Strip(Modifier.above(frame.first)) {
            back()
            Heading("The Book of Tea", Modifier.weight(1f)) { Detail("Okakura Kakuzo, 1906") }
        }
        Strip(Modifier.above(frame.second)) {
            Heading(book.title(opening.chapter), Modifier.weight(1f)) { PageCount(pageCount) }
            contents()
        }
        Strip(Modifier.below(frame.first)) { TextSize(state) }
        Strip(Modifier.below(frame.second), content = slider)
    } else {
        Strip(Modifier.above(frame.first)) {
            back()
            Heading(book.title(opening.chapter), Modifier.weight(1f)) { PageCount(pageCount) }
            contents()
        }
        Strip(Modifier.below(frame.second ?: frame.first)) {
            SmallerText(state)
            slider()
            LargerText(state)
        }
    }
}

@Composable
private fun Strip(modifier: Modifier, content: @Composable RowScope.() -> Unit) =
    Row(modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically, content)

@Composable
private fun Heading(title: String, modifier: Modifier, detail: @Composable () -> Unit) {
    Column(modifier) {
        FittingText(title, Orime.type.label, maxLines = 1)
        detail()
    }
}

@Composable
private fun Detail(text: String) =
    FittingText(text, Orime.type.small, color = Orime.sheet.onGroundSoft, maxLines = 1)

@Composable
private fun PageCount(text: String) =
    RollingText(text, Orime.type.small, color = Orime.sheet.onGroundSoft)

@Composable
private fun TextSize(state: ReaderState) {
    SmallerText(state)
    LargerText(state)
}

@Composable
private fun SmallerText(state: ReaderState) =
    PaperIconButton(
        R.drawable.ic_text_decrease,
        "Smaller text",
        state::reduce,
        enabled = state.canReduce
    )

@Composable
private fun LargerText(state: ReaderState) =
    PaperIconButton(
        R.drawable.ic_text_increase,
        "Larger text",
        state::enlarge,
        enabled = state.canEnlarge
    )
