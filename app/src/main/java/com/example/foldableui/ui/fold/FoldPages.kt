package com.example.foldableui.ui.fold

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateBounds
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.Orime
import kotlin.math.roundToInt

/** Space between a page's edge, or the crease, and what is printed on it. */
val PageMargin = 20.dp

/**
 * Two pages laid out around the crease: side by side when unfolded, one above the other on a
 * tabletop. A phone has no crease, so there the first takes up [share] of the height. Both keep
 * their state, and glide to their new places, when the posture changes.
 */
@Composable
fun FoldPages(
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    share: Float = 0.5f,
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
            val bounds = pageBounds(fold.spread, share, constraints.maxWidth, constraints.maxHeight)
            val pages = slots.zip(bounds) { slot, box ->
                slot.measure(
                    Constraints.fixed(
                        box.width,
                        box.height
                    )
                )
            }
            layout(constraints.maxWidth, constraints.maxHeight) {
                pages.zip(bounds).forEach { (page, box) -> page.place(box.topLeft) }
            }
        }
    }
}

private fun Density.pageBounds(
    spread: Spread,
    share: Float,
    width: Int,
    height: Int
): List<IntRect> = when (spread) {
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

    Spread.Single -> {
        val rest = (height * share).roundToInt()
        listOf(IntRect(0, 0, width, rest), IntRect(0, rest, width, height))
    }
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

/** True where a single page is wide enough for two columns, as each half of an unfolded tabletop is. */
val hasWidePages: Boolean
    @Composable get() = LocalFold.current.let { it.spread !is Spread.Facing && it.window.width >= FacingMinWidth }

/** Two columns on one wide page. Each keeps clear only of the edges it touches. */
@Composable
fun WideColumns(first: @Composable () -> Unit, second: @Composable () -> Unit) {
    val insets = LocalPage.current
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            CompositionLocalProvider(LocalPage provides insets.copy(end = 0.dp), content = first)
        }
        Box(Modifier.weight(1f)) {
            CompositionLocalProvider(LocalPage provides insets.copy(start = 0.dp), content = second)
        }
    }
}

/** Padding that keeps content off the system bars, the dock and the crease. */
@Composable
fun Modifier.pagePadding(
    horizontal: Dp = PageMargin,
    vertical: Dp = PageMargin,
    top: Dp = vertical
): Modifier {
    val insets = LocalPage.current
    return padding(
        start = insets.start + horizontal,
        top = insets.top + top,
        end = insets.end + horizontal,
        bottom = insets.bottom + vertical,
    )
}

/** Keeps a page that is being written on above the keyboard, which already covers the dock. */
@Composable
fun Modifier.keepClearOfKeyboard(): Modifier =
    consumeWindowInsets(PaddingValues(bottom = LocalPage.current.bottom)).imePadding()

private val NarrowestWeek = 336.dp

/** Room for the seven days of a week, each wide enough to touch. On a narrow page that reaches into the margins. */
fun Modifier.sevenAcross(): Modifier = requiredWidthIn(min = NarrowestWeek)

private val FadeLength = 14.dp

/** Lets scrolling content fade out before it reaches the clock, the dock or the crease, if there is more there. */
@Composable
fun Modifier.fadeUnderBars(
    hiddenAbove: Density.() -> Float,
    hiddenBelow: Density.() -> Float,
    insets: PageInsets = LocalPage.current,
): Modifier {
    val ground = Orime.sheet.ground
    return drawWithContent {
        drawContent()
        val fade = FadeLength.toPx()
        val top = insets.top.toPx() + fade
        val bottom = insets.bottom.toPx() + fade
        val clear = ground.copy(alpha = 0f)
        val fromTop = Brush.verticalGradient(
            0f to ground,
            (top - fade) / top to ground,
            1f to clear,
            endY = top
        )
        drawRect(
            fromTop,
            size = Size(size.width, top),
            alpha = (hiddenAbove() / fade).coerceIn(0f, 1f)
        )
        val start = size.height - bottom
        val toBottom = Brush.verticalGradient(
            0f to clear,
            fade / bottom to ground,
            1f to ground,
            startY = start,
            endY = size.height
        )
        drawRect(
            toBottom,
            Offset(0f, start),
            Size(size.width, bottom),
            alpha = (hiddenBelow() / fade).coerceIn(0f, 1f)
        )
    }
}

/** A page that scrolls when its content is longer than the paper. [above] is the space over its first line. */
@Composable
fun Page(
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    spacing: Dp = 16.dp,
    above: Dp = PageMargin,
    content: @Composable ColumnScope.() -> Unit,
) {
    val fade = Modifier.fadeUnderBars(
        { scroll.value.toFloat() },
        { (scroll.maxValue - scroll.value).toFloat() })
    Column(
        modifier = modifier
            .fillMaxSize()
            .then(fade)
            .verticalScroll(scroll)
            .pagePadding(top = above),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/** A page of items that can come and go, in two columns where one page is wide enough for them. */
@Composable
fun LazyPage(
    modifier: Modifier = Modifier,
    scroll: LazyGridState = rememberLazyGridState(),
    spacing: Dp = 10.dp,
    content: LazyGridScope.() -> Unit,
) {
    val insets = LocalPage.current
    val fade = Modifier.fadeUnderBars(
        hiddenAbove = { if (scroll.firstVisibleItemIndex > 0) FadeLength.toPx() else scroll.firstVisibleItemScrollOffset.toFloat() },
        hiddenBelow = { if (scroll.canScrollForward) FadeLength.toPx() else 0f },
    )
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (hasWidePages) 2 else 1),
        modifier = modifier
            .fillMaxSize()
            .then(fade),
        state = scroll,
        contentPadding = PaddingValues(
            start = insets.start + PageMargin,
            top = insets.top + PageMargin,
            end = insets.end + PageMargin,
            bottom = insets.bottom + PageMargin,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}
