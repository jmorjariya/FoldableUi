package com.example.foldableui.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

private const val READABLE = 4.5f

class SheetContrastTest {

    @Test
    fun `text on every sheet is readable in light and dark`() {
        val failures = Sheet.entries.flatMap { sheet ->
            listOf(false, true).flatMap { dark -> sheet.colors(dark).textPairs().map { Triple(sheet, dark, it) } }
        }.filter { (_, _, pair) -> contrast(pair.text, pair.behind) < READABLE }

        assertTrue(failures.joinToString("\n") { (s, dark, p) -> "$s dark=$dark ${p.name}" }, failures.isEmpty())
    }

    @Test
    fun `neutral text is readable on the desk and on paper`() {
        listOf(LightPaper, DarkPaper).forEach { paper ->
            listOf(paper.ink, paper.inkSoft).forEach { text ->
                assertTrue(contrast(text, paper.desk) >= READABLE)
                assertTrue(contrast(text, paper.paper) >= READABLE)
            }
        }
    }

    private data class TextPair(val name: String, val text: Color, val behind: Color)

    private fun SheetColors.textPairs() = listOf(
        TextPair("onGround/ground", onGround, ground),
        TextPair("onGroundSoft/ground", onGroundSoft, ground),
        TextPair("onGround/raised", onGround, raised),
        TextPair("onGroundSoft/raised", onGroundSoft, raised),
        TextPair("onFront/front", onFront, front),
        TextPair("onBack/back", onBack, back),
    )

    private fun contrast(a: Color, b: Color): Float {
        val (darker, lighter) = listOf(a.luminance(), b.luminance()).sorted()
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
