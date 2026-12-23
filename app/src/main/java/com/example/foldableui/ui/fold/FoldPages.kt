package com.example.foldableui.ui.fold

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateBounds
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.Motion

/** Space between a page's edge, or the crease, and what is printed on it. */
val PageMargin = 20.dp

/**
 * Two pages laid out around the crease: side by side when unfolded, one above the other on a
 * tabletop. Both keep their state, and glide to their new places, when the posture changes.
 */
@Composable
fun FoldPages(
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fold = LocalFold.current
    val (firstInsets, secondInsets) = fold.pageInsets
    LookaheadScope {
        Layout(
            content = {
                PageSlot(firstInsets, this, first)
                PageSlot(secondInsets, this, second)
            },
            modifier = modifier.fillMaxSize(),
        ) { slots, constraints ->
            val bounds = pageBounds(fold.spread, constraints.maxWidth, constraints.maxHeight)
            val pages = slots.zip(bounds) { slot, box -> slot.measure(Constraints.fixed(box.width, box.height)) }
            layout(constraints.maxWidth, constraints.maxHeight) {
                pages.zip(bounds) { page, box -> page.place(box.topLeft) }
            }
        }
    }
}

private fun Density.pageBounds(spread: Spread, width: Int, height: Int): List<IntRect> = when (spread) {
    is Spread.Facing -> {
        val crease = spread.first.roundToPx().coerceIn(0, width)
        val rest = (crease + spread.gutter.roundToPx()).coerceAtMost(width)
        listOf(IntRect(0, 0, crease, height), IntRect(rest, 0, width, height))
    }

    is Spread.Stacked -> {
        val crease = spread.first.roundToPx().coerceIn(0, height)
        val rest = (crease + spread.gutter.roundToPx()).coerceAtMost(height)
        listOf(IntRect(0, 0, width, crease), IntRect(0, rest, width, height))
    }

    Spread.Single -> listOf(IntRect(0, 0, width, height / 2), IntRect(0, height / 2, width, height))
}

/** Moves to a new size and place inside [scope] whenever the layout puts it somewhere else. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.glide(scope: LookaheadScope): Modifier =
    animateBounds(scope, boundsTransform = BoundsTransform { _, _ -> Motion.glide() })

@Composable
private fun PageSlot(insets: PageInsets, scope: LookaheadScope, content: @Composable () -> Unit) {
    Box(Modifier.glide(scope)) {
        CompositionLocalProvider(LocalPage provides insets, content = content)
    }
}

/** Padding that keeps content off the system bars, the dock and the crease. */
@Composable
fun Modifier.pagePadding(horizontal: Dp = PageMargin, vertical: Dp = PageMargin): Modifier {
    val insets = LocalPage.current
    return padding(
        start = insets.start + horizontal,
        top = insets.top + vertical,
        end = insets.end + horizontal,
        bottom = insets.bottom + vertical,
    )
}

/** A page that scrolls when its content is longer than the paper. */
@Composable
fun Page(
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    spacing: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(scroll).pagePadding(),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}
