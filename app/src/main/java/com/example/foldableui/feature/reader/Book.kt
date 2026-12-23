package com.example.foldableui.feature.reader

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em

/** A chapter ready to be set: all its paragraphs in one text, so any place in it is a single number. */
@Immutable
class Chapter(val title: String, val text: AnnotatedString)

private const val HEADING = "\n# "
private const val VERSE_BREAK = " | "

private val flushLeft = ParagraphStyle(textIndent = TextIndent())
private val indented = ParagraphStyle(textIndent = TextIndent(firstLine = 1.3.em))
private val verse = ParagraphStyle(textIndent = TextIndent(firstLine = 1.3.em, restLine = 1.3.em))

/** Reads the book as it is stored: a paragraph to a line, `#` before titles, bars between lines of verse. */
fun parseBook(source: String): List<Chapter> =
    "\n$source".split(HEADING).drop(1).map { part ->
        val lines = part.lines().filter(String::isNotBlank)
        Chapter(lines.first(), chapterText(lines.drop(1)))
    }

private fun chapterText(paragraphs: List<String>): AnnotatedString = buildAnnotatedString {
    paragraphs.forEachIndexed { index, paragraph ->
        val style = when {
            VERSE_BREAK in paragraph -> verse
            index == 0 -> flushLeft
            else -> indented
        }
        withStyle(style) { append(paragraph.replace(VERSE_BREAK, "\n")) }
    }
}

/** Part of the text with a new line between paragraphs, which the typeset text shows by indenting. */
fun AnnotatedString.spoken(start: Int, end: Int): String =
    paragraphStyles
        .filter { it.start < end && it.end > start }
        .joinToString("\n") { text.substring(maxOf(it.start, start), minOf(it.end, end)) }
