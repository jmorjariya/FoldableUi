package com.example.foldableui.feature.reader

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

class BookTest {

    @Test
    fun `chapters start at their headings and keep every paragraph`() {
        val book = parseBook("# One\nFirst.\nSecond.\n# Two\nThird.\n")

        assertEquals(listOf("One", "Two"), book.map(Chapter::title))
        assertEquals(listOf("First.", "Second."), book.first().text.paragraphs())
    }

    @Test
    fun `verse keeps its line breaks`() {
        assertEquals("The sea\nThe moon", parseBook("# One\nThe sea | The moon").single().text.text)
    }

    @Test
    fun `part of a chapter is read out with its paragraphs apart`() {
        val text = parseBook("# One\nFirst.\nSecond.").single().text

        assertEquals("rst.\nSec", text.spoken(start = 2, end = 9))
    }

    @Test
    fun `the book in the app is complete and clean`() {
        val book = parseBook(File("src/main/res/raw/book_of_tea.txt").readText())

        assertEquals(7, book.size)
        book.forEach { chapter ->
            val text = chapter.text.text
            assertFalse(chapter.title, listOf("--", "  ", "\"", "_", "|", "Gutenberg").any { it in text })
        }
    }

    private fun AnnotatedString.paragraphs() = paragraphStyles.map { text.substring(it.start, it.end) }
}
