package com.example.foldableui.ui.fold

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/** Width of the dock when it stands at the side of an unfolded device. */
val RailWidth = 84.dp

/** Height of the dock along the bottom of a phone or tabletop, and the gap around it. */
val DockHeight = 68.dp
val DockGap = 10.dp
private val UnderDock = DockHeight + DockGap * 2

/** The first page is never narrower than this with the dock beside it. Where it would be, the dock lies under it. */
private val NarrowestBesideDock = 288.dp

enum class DockSide { None, Bottom, Start }

/** Space that system bars and the dock take from the edges of a page. */
@Immutable
data class PageInsets(
    val start: Dp = 0.dp,
    val top: Dp = 0.dp,
    val end: Dp = 0.dp,
    val bottom: Dp = 0.dp,
)

/** Everything a screen needs to know about the device it is on. */
@Immutable
data class FoldEnvironment(
    val window: DpSize,
    val spread: Spread,
    val dock: DockSide,
    val insets: PageInsets = PageInsets(),
) {
    /** Insets of the first page, then the second: edges that meet at the crease need none, and only the first has the dock. */
    val pageInsets: Pair<PageInsets, PageInsets>
        get() = when (spread) {
            is Spread.Facing -> {
                val underDock = if (dock == DockSide.Bottom) UnderDock else 0.dp
                insets.copy(end = 0.dp) to insets.copy(
                    start = 0.dp,
                    bottom = insets.bottom - underDock
                )
            }

            else -> insets.copy(bottom = 0.dp) to insets.copy(top = 0.dp)
        }
}

fun foldEnvironment(
    window: DpSize,
    hinge: Hinge?,
    hasDock: Boolean,
    insets: PageInsets = PageInsets(),
): FoldEnvironment {
    val spread = spreadFor(window, hinge)
    val dock = when {
        !hasDock -> DockSide.None
        spread is Spread.Facing && spread.first - RailWidth >= NarrowestBesideDock -> DockSide.Start
        else -> DockSide.Bottom
    }
    val besideDock = if (spread is Spread.Facing && dock == DockSide.Start) {
        spread.copy(first = spread.first - RailWidth)
    } else {
        spread
    }
    val aboveDock = if (dock == DockSide.Bottom) {
        insets.copy(bottom = insets.bottom + UnderDock)
    } else {
        insets
    }
    return FoldEnvironment(window, besideDock, dock, aboveDock)
}

val LocalFold = compositionLocalOf {
    FoldEnvironment(DpSize(412.dp, 891.dp), Spread.Single, DockSide.None)
}

/** Insets of the page currently being composed. [FoldPages] narrows them for each half. */
val LocalPage = compositionLocalOf { PageInsets() }

/** The hinge reported by the window manager, or null when nothing folds through this window. */
@Composable
fun currentHinge(): Hinge? {
    val info = currentWindowAdaptiveInfoV2().windowPosture.hingeList.firstOrNull() ?: return null
    return with(LocalDensity.current) {
        val bounds = info.bounds
        Hinge(
            bounds = DpRect(
                bounds.left.toDp(),
                bounds.top.toDp(),
                bounds.right.toDp(),
                bounds.bottom.toDp()
            ),
            isVertical = info.isVertical,
            isHalfOpen = !info.isFlat,
        )
    }
}
