package com.example.foldableui.feature.reader

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.width
import com.example.foldableui.ui.fold.FoldEnvironment
import com.example.foldableui.ui.fold.Spread

/** Height of the strips of controls above and below the book. */
internal val StripHeight = 68.dp
private val Edge = 14.dp

/** Beyond this the eye loses its line on the way back, however wide the page is. */
private val WidestLine = 600.dp
private val SideMargin = 26.dp
internal val TopMargin = 24.dp
internal val FolioHeight = 38.dp

/**
 * Where the pages lie in the window. The crease of the device is the spine of the book, so there are
 * two pages beside it when unfolded, two above each other on a tabletop, and one on a phone.
 */
@Immutable
internal data class BookFrame(val first: DpRect, val second: DpRect?, val isUpright: Boolean) {

    val isFacing: Boolean get() = second != null && isUpright

    /** Everything from the first page to the last. */
    val whole: DpRect
        get() = second?.let { first.copy(right = it.right, bottom = it.bottom) } ?: first

    /** Size of the block of text on each page. */
    val column: DpSize
        get() {
            val width = min(first.width, second?.width ?: first.width)
            val height = min(first.height, second?.height ?: first.height)
            return DpSize(
                (width - SideMargin * 2).coerceAtMost(WidestLine),
                height - TopMargin - FolioHeight
            )
        }
}

internal fun bookFrame(fold: FoldEnvironment): BookFrame {
    val left = fold.insets.start + Edge
    val top = fold.insets.top + StripHeight
    val right = fold.window.width - fold.insets.end - Edge
    val bottom = fold.window.height - fold.insets.bottom - StripHeight
    return when (val spread = fold.spread) {
        is Spread.Facing -> BookFrame(
            first = DpRect(left, top, spread.first, bottom),
            second = DpRect(spread.first + spread.gutter, top, right, bottom),
            isUpright = true,
        )

        is Spread.Stacked -> BookFrame(
            first = DpRect(left, top, right, spread.first),
            second = DpRect(left, spread.first + spread.gutter, right, bottom),
            isUpright = false,
        )

        Spread.Single -> BookFrame(
            DpRect(left, top, right, bottom),
            second = null,
            isUpright = true
        )
    }
}

internal fun Modifier.at(rect: DpRect): Modifier =
    offset(rect.left, rect.top).size(rect.width, rect.height)

internal fun Modifier.above(rect: DpRect, height: Dp = StripHeight): Modifier =
    offset(rect.left, rect.top - height).size(rect.width, height)

internal fun Modifier.below(rect: DpRect, height: Dp = StripHeight): Modifier =
    offset(rect.left, rect.bottom).size(rect.width, height)
