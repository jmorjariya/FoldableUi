package com.example.foldableui.feature.reader

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.center
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.app.Destination
import com.example.foldableui.app.OrimeApp
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.runOrime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class ReaderScreenTest {

    private val book = parseBook(File("src/main/res/raw/book_of_tea.txt").readText())

    @Test
    fun `turning every page of a chapter shows all of it on a phone`() = readsWholeChapter(TestWindow.GalaxyS26Ultra)

    @Test
    fun `turning every page of a chapter shows all of it beside a crease`() = readsWholeChapter(TestWindow.Unfolded)

    @Test
    fun `turning every page of a chapter shows all of it on a tabletop`() = readsWholeChapter(TestWindow.Tabletop)

    @Test
    fun `turning every page still shows all of a chapter after the text has grown`() = readsWholeChapter {
        repeat(2) { onNodeWithContentDescription("Larger text").performClick() }
        waitForIdle()
    }

    @Test
    fun `turning every page still shows all of a chapter after the device has opened`() = readOnFolding { unfoldTo ->
        unfoldTo(TestWindow.Unfolded)
        assertReadsWholeChapter()
    }

    private fun readsWholeChapter(
        window: TestWindow = TestWindow.GalaxyS26Ultra,
        prepare: ComposeUiTest.() -> Unit = {},
    ) = read(window) {
        prepare()
        assertReadsWholeChapter()
    }

    private fun ComposeUiTest.assertReadsWholeChapter() {
        val seen = StringBuilder()
        var turns = 0
        while (shown().firstOrNull()?.let { it in book[1].text.spokenWhole() } != true) {
            assertTrue("The chapter never ends", turns++ < MOST_TURNS)
            shown().forEach(seen::append)
            turn("Next page")
        }
        assertEquals(book[0].text.text.filterNot(Char::isWhitespace), seen.filterNot(Char::isWhitespace).toString())
    }

    @Test
    fun `larger text keeps the place in the book`() = read {
        repeat(4) { turn("Next page") }
        val firstWords = shown().first().take(40)

        repeat(2) { onNodeWithContentDescription("Larger text").performClick() }

        assertTrue(shown().first().contains(firstWords.take(25)))
    }

    @Test
    fun `folding the device keeps the place in the book`() = readOnFolding { change ->
        repeat(5) { turn("Next page") }
        val words = shown().first().take(25)

        listOf(TestWindow.Unfolded, TestWindow.Tabletop).forEach {
            change(it)
            assertTrue(it.name, shown().joinToString("\n").contains(words))
        }
        change(TestWindow.GalaxyS26Ultra)
        assertEquals(words, shown().first().take(25))
    }

    @Test
    fun `a swipe turns the page and a short one lets it fall back`() = read {
        val first = shown()

        pages().onFirst().performTouchInput {
            down(center)
            repeat(6) { moveBy(Offset(-20f, 0f), delayMillis = 100) }
            up()
        }
        waitForIdle()
        assertEquals(first, shown())

        pages().onFirst().performTouchInput { swipeLeft() }
        waitForIdle()
        assertNotEquals(first, shown())
    }

    @Test
    fun `on a tabletop pages turn upwards around the crease`() = read(TestWindow.Tabletop) {
        val first = shown()

        pages()[1].performTouchInput { swipeUp() }
        waitForIdle()

        assertNotEquals(first, shown())
    }

    @Test
    fun `a folded corner marks the page and is found again in the contents`() = read {
        repeat(3) { turn("Next page") }
        val marked = shown()
        mark().assertIsOff().performClick()
        mark().assertIsOn()

        turn("Next page")
        mark().assertIsOff()
        onNodeWithContentDescription("Contents").performClick()
        onNode(hasText(marked.first().take(20), substring = true) and hasClickAction()).performClick()

        assertEquals(marked, shown())
        mark().assertIsOn()
    }

    @Test
    fun `the contents open any chapter`() = read {
        onNodeWithContentDescription("Contents").performClick()
        onNode(hasText("Flowers") and hasClickAction()).performClick()

        assertTrue(book[5].text.spokenWhole().startsWith(shown().first().take(30)))
    }

    @Test
    fun `controls stay where they are while a page turns`() = read {
        fun controls() = listOf("Back", "Contents", "Smaller text", "Larger text")
            .map { onNodeWithContentDescription(it).getUnclippedBoundsInRoot() }
        val before = controls()

        mainClock.autoAdvance = false
        pages().onFirst().performCustomAccessibilityActionWithLabel("Next page")
        repeat(8) {
            mainClock.advanceTimeBy(80)
            assertEquals(before, controls())
        }
    }

    /** Begins on a phone and lets [check] change the shape of the window while the book is open. */
    private fun readOnFolding(check: ComposeUiTest.(change: (TestWindow) -> Unit) -> Unit) = runComposeUiTest {
        var window by mutableStateOf(TestWindow.GalaxyS26Ultra)
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(window.size)) {
                OrimeApp(start = listOf(Destination.Reader), hinge = window.hinge)
            }
        }
        check {
            window = it
            waitForIdle()
        }
    }

    private fun read(window: TestWindow = TestWindow.GalaxyS26Ultra, check: suspend ComposeUiTest.() -> Unit) =
        runOrime(window, Destination.Reader, check = check)

    private fun ComposeUiTest.pages() = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))

    private fun ComposeUiTest.shown(): List<String> =
        pages().fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].single().text }

    private fun ComposeUiTest.turn(action: String) {
        pages().onFirst().performCustomAccessibilityActionWithLabel(action)
        waitForIdle()
    }

    private fun ComposeUiTest.mark() = onNode(isToggleable() and hasContentDescription("Bookmark", substring = true))

    private fun androidx.compose.ui.text.AnnotatedString.spokenWhole() = spoken(0, length)

    private companion object {
        /** More than any chapter needs at any size of text. */
        const val MOST_TURNS = 60
    }
}
