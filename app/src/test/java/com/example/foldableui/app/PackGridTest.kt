package com.example.foldableui.app

import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.setWindow
import com.example.foldableui.ui.motion.ENTRANCE_MILLIS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class PackGridTest {

    @Test
    fun `the grid takes the shape of the page it is given`() {
        assertEquals("tall page", 3, columnsFor(DpSize(386.dp, 740.dp), 12))
        assertEquals("half a phone", 4, columnsFor(DpSize(372.dp, 330.dp), 12))
        assertEquals("tabletop", 6, columnsFor(DpSize(840.dp, 300.dp), 12))
    }

    @Test
    fun `no sheet is cut off while they are dealt out`() =
        listOf(TestWindow.Unfolded, TestWindow.GalaxyS26Ultra, TestWindow.Tabletop).forEach { window ->
            setWindow(window)
            runComposeUiTest {
                mainClock.autoAdvance = false
                setContent { OrimeApp(start = listOf(Destination.Pack), hinge = window.hinge) }

                (0..ENTRANCE_MILLIS step FRAMES_APART).forEach { now ->
                    mainClock.advanceTimeBy(FRAMES_APART.toLong())
                    val cut = Destination.packed.filter { swatch(it).isCutOff() }
                    assertTrue("${window.name}, after $now ms: ${cut.map { it.title }}", cut.isEmpty())
                }
            }
        }

    private fun ComposeUiTest.swatch(destination: Destination): SemanticsNode =
        onNode(hasText(destination.title) and hasClickAction() and hasAnyAncestor(hasScrollAction()) and !hasText(destination.blurb))
            .fetchSemanticsNode()

    private fun SemanticsNode.isCutOff(): Boolean {
        val place = layoutInfo.coordinates
        val root = place.findRootCoordinates()
        return root.localBoundingBoxOf(place, clipBounds = true) != root.localBoundingBoxOf(place, clipBounds = false)
    }

    private companion object {
        const val FRAMES_APART = 64
    }
}
