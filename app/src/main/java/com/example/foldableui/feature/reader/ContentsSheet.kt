package com.example.foldableui.feature.reader

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.ui.components.paperShadow
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.Creases
import com.example.foldableui.ui.paper.creased
import com.example.foldableui.ui.theme.CardShape
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime

private const val EDGE_ON = 90f
private const val SNIPPET_LENGTH = 90

/** The list of chapters and folded corners, on a sheet that folds down over the page. */
@Composable
internal fun ContentsSheet(
    isOpen: Boolean,
    book: TypesetBook,
    state: ReaderState,
    rect: DpRect,
    onOpen: (Place) -> Unit,
) {
    val fold by animateFloatAsState(if (isOpen) 1f else 0f, Motion.settle(), label = "contents")
    val isVisible by remember { derivedStateOf { fold > 0.01f } }
    if (!isVisible) return
    val sheet = Orime.sheet
    CompositionLocalProvider(LocalContentColor provides sheet.onFront) {
        Column(
            Modifier
                .at(rect)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    rotationX = -EDGE_ON * (1f - fold)
                }
                .paperShadow()
                .clip(CardShape)
                .creased(sheet.front, Creases.Fan)
                .clickable(interactionSource = null, indication = null, enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
        ) {
            repeat(CHAPTERS) { chapter ->
                ChapterRow(
                    numeral(chapter),
                    book.title(chapter),
                    isCurrent = chapter == state.place.chapter
                ) {
                    onOpen(Place(chapter, offset = 0))
                }
            }
            Marks(book, state.marks, onOpen)
        }
    }
}

@Composable
private fun ChapterRow(numeral: String, title: String, isCurrent: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .clip(ControlShape)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(numeral, Modifier.width(40.dp), style = Orime.type.label)
        Text(title, Modifier.weight(1f), style = Orime.type.heading)
        if (isCurrent) Icon(
            painterResource(R.drawable.ic_check),
            "You are here",
            Modifier.size(20.dp)
        )
    }
}

@Composable
private fun Marks(book: TypesetBook, marks: List<Place>, onOpen: (Place) -> Unit) {
    Column(Modifier.padding(horizontal = 12.dp, vertical = 16.dp), Arrangement.spacedBy(4.dp)) {
        Text("Folded corners", Modifier.semantics { heading() }, style = Orime.type.label)
        if (marks.isEmpty()) Text(
            "Fold the corner of a page to find it again here.",
            style = Orime.type.body
        )
    }
    marks.forEach { mark ->
        val text = book.text(mark.chapter)
        val snippet =
            text.spoken(mark.offset, (mark.offset + SNIPPET_LENGTH).coerceAtMost(text.length))
        ChapterRowForMark(numeral(mark.chapter), snippet) { onOpen(mark) }
    }
}

@Composable
private fun ChapterRowForMark(numeral: String, snippet: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .clip(ControlShape)
            .heightIn(min = 60.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(numeral, Modifier.width(40.dp), style = Orime.type.label)
        Text(
            snippet,
            Modifier.weight(1f),
            style = Orime.type.body,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
