package com.example.foldableui.ui.fold

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width

/** Narrower than this and two pages side by side would both be too cramped to read. */
val FacingMinWidth = 600.dp

/** Where the screen folds, in window coordinates. */
@Immutable
data class Hinge(val bounds: DpRect, val isVertical: Boolean, val isHalfOpen: Boolean)

/** How the window is laid out. Screens are written against this, never against a device. */
@Immutable
sealed interface Spread {

    /** One page: phones, cover screens, narrow split-screen windows. */
    data object Single : Spread

    /** Two pages side by side. The left one is [first] wide and the [gutter] covers the crease. */
    data class Facing(val first: Dp, val gutter: Dp) : Spread

    /** Tabletop: one page stands up, the other lies flat. The upper is [first] tall. */
    data class Stacked(val first: Dp, val gutter: Dp) : Spread
}

fun spreadFor(window: DpSize, hinge: Hinge?): Spread = when {
    hinge != null && !hinge.isVertical && hinge.isHalfOpen ->
        Spread.Stacked(first = hinge.bounds.top, gutter = hinge.bounds.height)

    window.width < FacingMinWidth -> Spread.Single

    hinge != null && hinge.isVertical ->
        Spread.Facing(first = hinge.bounds.left, gutter = hinge.bounds.width)

    else -> Spread.Facing(first = window.width / 2, gutter = 0.dp)
}
