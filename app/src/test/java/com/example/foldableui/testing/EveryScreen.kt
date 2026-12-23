package com.example.foldableui.testing

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.example.foldableui.app.Destination
import org.junit.Assert.assertEquals

/** Checks what must hold for all screens on all devices, whatever is on them. */
@OptIn(ExperimentalTestApi::class)
fun everyScreen(window: TestWindow, fontScale: Float = 1f) {
    val problems = Destination.entries.flatMap { destination ->
        buildList {
            runOrime(window, destination, fontScale = fontScale) {
                assertShowing(destination)
                val controls = controls()
                addAll(controls.filter { it.label().isBlank() }.map { "has no label: ${it.boundsInRoot}" })
                addAll(controls.filter { it.isTooSmall() }.map { "${it.label()} is too small to touch: ${it.size}" })
                addAll(controls.filter { it.crossesCrease(window) }.map { "${it.label()} lies on the crease" })
                addAll(controls.filter { it.isOutOfReach(window) }.map { "${it.label()} cannot be reached: ${it.boundsInRoot}" })
                val dock = controls.filter { it.isDockTab() }
                addAll(controls.filter { it.liesUnder(dock) }.map { "${it.label()} lies under the dock" })
                addAll(texts { it.isCutOff() && !it.isShortened() }.map { "text is cut off: $it" })
                addAll(texts { it.breaksAWord() }.map { "a word is broken in two: $it" })
                addAll(collidingTexts().map { "two texts overlap: $it" })
            }
        }.map { "${destination.title}: $it" }
    }
    assertEquals("", problems.joinToString("\n"))
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.controls(): List<SemanticsNode> =
    onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes()

private fun SemanticsNode.label(): String {
    val texts = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    val hint = listOfNotNull(config.getOrNull(SemanticsProperties.HintText))
    return (texts + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + hint).joinToString(" ")
}

/** Scrolled out of sight, a control has no touch bounds, so its own size counts as well. */
private fun SemanticsNode.isTooSmall(): Boolean {
    val smallest = with(layoutInfo.density) { 47.5f.dp.toPx() }
    return maxOf(touchBoundsInRoot.width, size.width.toFloat()) < smallest ||
        maxOf(touchBoundsInRoot.height, size.height.toFloat()) < smallest
}

/** Neither on the screen nor on something that can be scrolled to bring it there. */
private fun SemanticsNode.isOutOfReach(window: TestWindow): Boolean {
    val place = Rect(positionInRoot, size.toSize())
    val screen = with(layoutInfo.density) { window.size.toSize().toRect().inflate(1f) }
    return screen.intersect(place) != place && !canBeScrolled() && !isOnMap()
}

/** The map can be dragged, and the timetable beside it lists every stop. */
private fun SemanticsNode.isOnMap() = label().endsWith("on the map")

private fun SemanticsNode.liesUnder(dock: List<SemanticsNode>): Boolean =
    this !in dock && !canBeScrolled() && !coversMostOfTheScreen() && dock.any { it.boundsInRoot.overlaps(boundsInRoot) }

private fun SemanticsNode.coversMostOfTheScreen(): Boolean =
    layoutInfo.coordinates.findRootCoordinates().size.let { screen -> size.height > screen.height / 3 }

private fun SemanticsNode.isDockTab(): Boolean =
    config.getOrNull(SemanticsProperties.Role) == Role.Tab && label() in Destination.docked.map { it.title }

private fun SemanticsNode.canBeScrolled(): Boolean =
    generateSequence(parent) { it.parent }.any { SemanticsActions.ScrollBy in it.config }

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

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.texts(matching: (TextLayoutResult) -> Boolean): List<String> = textLayouts().filter(matching).map { it.content }

/** Pairs of neighbours that lie across each other. One that contains the other is a stack, not a collision. */
@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.collidingTexts(): List<String> =
    onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .filter { it.label().isNotBlank() }
        .groupBy { it.parent?.id }
        .values
        .flatMap { neighbours ->
            neighbours.zipWithNext().filter { (one, next) ->
                val shared = one.boundsInRoot.intersect(next.boundsInRoot)
                shared.width > 1f && shared.height > 1f && shared != one.boundsInRoot && shared != next.boundsInRoot
            }
        }
        .map { (one, next) -> "${one.label()} / ${next.label()}" }

/** Ending a preview in dots is a choice somebody made; running out of room is not. */
private fun TextLayoutResult.isShortened() = layoutInput.overflow == TextOverflow.Ellipsis
