package com.example.foldableui.feature.reader

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult

/** A spot in the book that stays the same whatever the size of the text or the shape of the page. */
@Immutable
data class Place(val chapter: Int, val offset: Int)

/** One page: the lines of its chapter it carries, and the part of the text they hold. */
@Immutable
data class BookPage(
    val chapter: Int,
    val number: Int,
    val lines: IntRange,
    val start: Int,
    val end: Int
) {
    val place get() = Place(chapter, start)

    operator fun contains(place: Place) =
        place.chapter == chapter && place.offset in start until end
}

/** What lies open: the [index]th page of a chapter on a phone, or its [index]th pair of pages around a crease. */
@Immutable
data class Opening(val chapter: Int, val index: Int)

/** Shares lines out over pages in order, as many as fit on each. The first page may be shorter. */
fun breakIntoPages(
    lineCount: Int,
    top: (Int) -> Float,
    bottom: (Int) -> Float,
    firstHeight: Float,
    height: Float,
): List<IntRange> = buildList {
    var first = 0
    while (first < lineCount) {
        val room = if (isEmpty()) firstHeight else height
        var last = first
        while (last + 1 < lineCount && bottom(last + 1) - top(first) <= room) last++
        add(first..last)
        first = last + 1
    }
}

/** Room for text on a page, in pixels. The first page of a chapter gives some of it to the title. */
@Immutable
data class TextArea(val height: Float, val titleHeight: Float)

/** The book set for one size of page and text. A chapter is only set once somebody gets to it. */
@Stable
class TypesetBook(
    private val book: List<Chapter>,
    private val pagesPerOpening: Int,
    area: TextArea,
    set: (AnnotatedString) -> TextLayoutResult,
) {
    private class Typeset(val layout: TextLayoutResult, val pages: List<BookPage>)

    private val chapters = book.mapIndexed { index, chapter ->
        lazy(LazyThreadSafetyMode.NONE) {
            val layout = set(chapter.text)
            Typeset(layout, layout.pages(index, area))
        }
    }

    fun text(chapter: Int): AnnotatedString = book[chapter].text

    fun title(chapter: Int): String = book[chapter].title

    fun layout(chapter: Int): TextLayoutResult = chapters[chapter].value.layout

    fun pages(chapter: Int): List<BookPage> = chapters[chapter].value.pages

    /** The pages of [opening]; the last pair of a chapter may have nothing on its second page. */
    fun pages(opening: Opening): List<BookPage?> =
        List(pagesPerOpening) { pages(opening.chapter).getOrNull(opening.index * pagesPerOpening + it) }

    fun openingAt(place: Place): Opening {
        val page = pages(place.chapter).indexOfLast { it.start <= place.offset }.coerceAtLeast(0)
        return Opening(place.chapter, page / pagesPerOpening)
    }

    /** The opening after ([direction] 1) or before (-1) this one, or null at either end of the book. */
    fun turned(from: Opening, direction: Int): Opening? {
        val index = from.index + direction
        return when {
            index in 0 until openings(from.chapter) -> from.copy(index = index)
            direction > 0 && from.chapter < book.lastIndex -> Opening(from.chapter + 1, 0)
            direction < 0 && from.chapter > 0 -> Opening(
                from.chapter - 1,
                openings(from.chapter - 1) - 1
            )

            else -> null
        }
    }

    private fun openings(chapter: Int) =
        (pages(chapter).size + pagesPerOpening - 1) / pagesPerOpening
}

private fun TextLayoutResult.pages(chapter: Int, area: TextArea): List<BookPage> =
    breakIntoPages(
        lineCount,
        ::getLineTop,
        ::getLineBottom,
        area.height - area.titleHeight,
        area.height
    )
        .mapIndexed { index, lines ->
            BookPage(chapter, index + 1, lines, getLineStart(lines.first), getLineEnd(lines.last))
        }
