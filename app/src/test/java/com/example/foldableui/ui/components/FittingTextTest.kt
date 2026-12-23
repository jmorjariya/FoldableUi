package com.example.foldableui.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.testing.breaksAWord
import com.example.foldableui.testing.isCutOff
import com.example.foldableui.testing.textLayouts
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.OrimeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class FittingTextTest {

    @Test
    fun `a long word gets smaller instead of breaking in two`() = inWidthOf(110.dp, { FittingText("Philosopher's Path", Orime.type.display) }) {
        val text = textLayouts().single()

        assertFalse(text.breaksAWord())
        assertFalse(text.isCutOff())
        assertTrue("${text.multiParagraph.height}", text.multiParagraph.height < 2 * 42f)
    }

    @Test
    fun `text with enough room looks like any other`() = inWidthOf(300.dp, {
        Column {
            Text("The Path", style = Orime.type.display)
            FittingText("The Path", Orime.type.display)
        }
    }) {
        val (usual, fitting) = textLayouts().map { it.size }

        assertEquals(usual, fitting)
    }

    @Test
    fun `a label on one line gets smaller instead of losing its end`() =
        inWidthOf(60.dp, { FittingText("Start timer", Orime.type.label, maxLines = 1) }) {
            val text = textLayouts().single()

            assertFalse(text.isCutOff())
            assertEquals(1, text.lineCount)
        }

    @Test
    fun `a rolling number that is too wide shrinks as a whole and keeps its height`() {
        val heights = listOf(300.dp, 90.dp).map { width ->
            var height = 0.dp
            inWidthOf(width, { RollingText("08:42", Orime.type.hero, Modifier.testTag("time"), isClock = true) }) {
                val time = onNodeWithTag("time").getUnclippedBoundsInRoot()
                assertTrue("$time", time.width <= width)
                assertFalse(textLayouts().any { it.isCutOff() })
                height = time.height
            }
            height
        }

        assertEquals(heights[0], heights[1])
    }

    private fun inWidthOf(width: Dp, content: @Composable () -> Unit, check: ComposeUiTest.() -> Unit) = runComposeUiTest {
        setContent { OrimeTheme { Box(Modifier.width(width)) { content() } } }
        check()
    }
}
