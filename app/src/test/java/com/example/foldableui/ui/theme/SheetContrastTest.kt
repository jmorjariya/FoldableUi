package com.example.foldableui.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.foldableui.app.Destination
import com.example.foldableui.app.colors
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

private const val READABLE = 4.5f
private const val VISIBLE = 3f

class SheetContrastTest {

    @Test
    fun `paper turned over never shows the colour of the sheet it lies on`() {
        val tones = listOf(-0.8f, -0.4f, 0f, 0.4f, 0.8f)
        Sheet.entries.forEach { sheet ->
            val colors = sheet.colors(dark = false).turnedOver()
            for (tone in tones) for (backness in listOf(0f, 1f)) {
                val facet = colors.facet(tone, backness)
                assertTrue("$sheet $tone $backness", distance(facet, sheet.front) > 0.18f)
            }
        }
    }

    private fun distance(a: Color, b: Color) =
        maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    @Test
    fun `text on every sheet is readable in light and dark`() {
        val failures = Sheet.entries.flatMap { sheet ->
            listOf(false, true).flatMap { dark -> sheet.colors(dark).textPairs().map { Triple(sheet, dark, it) } }
        }.filter { (_, _, pair) -> contrast(pair.text, pair.behind) < READABLE }

        assertTrue(failures.joinToString("\n") { (s, dark, p) -> "$s dark=$dark ${p.name}" }, failures.isEmpty())
    }

    @Test
    fun `text on sheets that lie coloured side up is readable in light and dark`() {
        val failures = Destination.entries.filter { it.isColourSideUp }.flatMap { screen ->
            listOf(false, true).flatMap { dark -> screen.sheet.colors(dark).colourSideUp().textPairs().map { Triple(screen, dark, it) } }
        }.filter { (_, _, pair) -> contrast(pair.text, pair.behind) < READABLE }

        assertTrue(failures.joinToString("\n") { (s, dark, p) -> "$s dark=$dark ${p.name}" }, failures.isEmpty())
    }

    @Test
    fun `icons and thin marks stand out from the paper on every screen in light and dark`() {
        val failures = Destination.entries.flatMap { screen ->
            listOf(LightPaper, DarkPaper).flatMap { paper ->
                val sheet = screen.colors(paper)
                listOf("ground" to sheet.ground, "raised" to sheet.raised)
                    .filter { (_, behind) -> contrast(sheet.mark, behind) < VISIBLE }
                    .map { (name, _) -> "$screen dark=${paper.isDark} $name" }
            }
        }

        assertTrue(failures.joinToString("\n"), failures.isEmpty())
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
        TextPair("onNotice/notice", onNotice, onGround),
    )

    private fun contrast(a: Color, b: Color): Float {
        val (darker, lighter) = listOf(a.luminance(), b.luminance()).sorted()
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
