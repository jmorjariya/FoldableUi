package com.example.foldableui.feature.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaginationTest {

    private fun pages(lines: Int, first: Float, rest: Float) =
        breakIntoPages(lines, top = { it * LINE }, bottom = { (it + 1) * LINE }, firstHeight = first, height = rest)

    @Test
    fun `every line lands on exactly one page, in order`() {
        assertEquals((0 until 47).toList(), pages(47, first = 35f, rest = 100f).flatten())
    }

    @Test
    fun `the first page leaves room for the opening of the chapter`() {
        assertEquals(listOf(0..2, 3..12), pages(47, first = 35f, rest = 100f).take(2))
    }

    @Test
    fun `no page holds more than fits on it`() {
        assertTrue(pages(47, first = 35f, rest = 100f).drop(1).all { it.count() * LINE <= 100f })
    }

    @Test
    fun `a line taller than the page still gets a page to itself`() {
        assertEquals(listOf(0..0, 1..1), pages(2, first = 5f, rest = 5f))
    }

    private companion object {
        const val LINE = 10f
    }
}
