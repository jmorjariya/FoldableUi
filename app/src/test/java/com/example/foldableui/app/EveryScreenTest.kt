package com.example.foldableui.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.assertShowing
import com.example.foldableui.testing.runOrime
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** What must hold for all screens on all devices, whatever is on them. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class EveryScreenTest {

    @Test
    fun `phones with a tall screen`() = everyScreen(TestWindow.GalaxyS26Ultra)

    @Test
    fun `a narrow cover screen`() = everyScreen(TestWindow.NarrowCover)

    @Test
    fun `an unfolded device`() = everyScreen(TestWindow.Unfolded)

    @Test
    fun `a small unfolded device`() = everyScreen(TestWindow.SmallUnfolded)

    @Test
    fun `a tabletop`() = everyScreen(TestWindow.Tabletop)

    @Test
    fun `a flip phone standing half open`() = everyScreen(TestWindow.FlipTabletop)

    @Test
    fun `a narrow cover screen with large text`() = everyScreen(TestWindow.NarrowCover, fontScale = 1.5f)

    private fun everyScreen(window: TestWindow, fontScale: Float = 1f) {
        val problems = Destination.entries.flatMap { destination ->
            buildList {
                runOrime(window, destination, fontScale = fontScale) {
                    assertShowing(destination)
                    val controls = controls()
                    addAll(controls.filter { it.label().isBlank() }.map { "has no label: ${it.config}" })
                    addAll(controls.filter { it.isTooSmall() }.map { "${it.label()} is too small to touch: ${it.size}" })
                    addAll(controls.filter { it.crossesCrease(window) }.map { "${it.label()} lies on the crease" })
                    if (fontScale == 1f) {
                        addAll(texts { it.isCutOff() && !it.isShortened() }.map { "text is cut off: $it" })
                        addAll(texts { it.breaksAWord() }.map { "a word is broken in two: $it" })
                    }
                }
            }.map { "${destination.title}: $it" }
        }
        assertEquals("", problems.joinToString("\n"))
    }

    private fun ComposeUiTest.controls(): List<SemanticsNode> =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes()

    private fun SemanticsNode.label(): String {
        val texts = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        return (texts + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()).joinToString(" ")
    }

    /** Scrolled out of sight, a control has no touch bounds, so its own size counts as well. */
    private fun SemanticsNode.isTooSmall(): Boolean {
        val smallest = with(layoutInfo.density) { 47.5f.dp.toPx() }
        return maxOf(touchBoundsInRoot.width, size.width.toFloat()) < smallest ||
            maxOf(touchBoundsInRoot.height, size.height.toFloat()) < smallest
    }

    /** Whole-page surfaces may cross the crease; a control somebody has to aim for may not. */
    private fun SemanticsNode.crossesCrease(window: TestWindow): Boolean {
        val hinge = window.hinge ?: return false
        val bounds = boundsInRoot
        return with(layoutInfo.density) {
            val isWholePage = bounds.width >= window.size.width.toPx() * 0.9f && bounds.height >= window.size.height.toPx() * 0.5f
            val crossing = if (hinge.isVertical) {
                bounds.left < hinge.bounds.left.toPx() - 1f && bounds.right > hinge.bounds.right.toPx() + 1f
            } else {
                hinge.isHalfOpen && bounds.top < hinge.bounds.top.toPx() - 1f && bounds.bottom > hinge.bounds.bottom.toPx() + 1f
            }
            crossing && !isWholePage
        }
    }

    private fun ComposeUiTest.texts(matching: (TextLayoutResult) -> Boolean): List<String> =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .mapNotNull { node ->
                val results = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                results.firstOrNull(matching)?.layoutInput?.text?.text
            }

    /** Not `hasVisualOverflow`: that is also true for any text narrower than the space it was offered. */
    private fun TextLayoutResult.isCutOff(): Boolean =
        multiParagraph.didExceedMaxLines ||
            multiParagraph.height > size.height + 1f ||
            (0 until lineCount).any { isLineEllipsized(it) || getLineRight(it) - getLineLeft(it) > size.width + 1f }

    /** Ending a preview in dots is a choice somebody made; running out of room is not. */
    private fun TextLayoutResult.isShortened() = layoutInput.overflow == TextOverflow.Ellipsis

    private fun TextLayoutResult.breaksAWord(): Boolean {
        val text = layoutInput.text.text
        return (0 until lineCount - 1).map(::getLineEnd).any { it in 1 until text.length && text[it - 1].isLetter() && text[it].isLetter() }
    }
}
