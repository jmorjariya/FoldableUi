package com.example.foldableui.feature.move

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.example.foldableui.ui.fold.fadeUnderBars
import com.example.foldableui.ui.fold.pagePadding

/**
 * A picture with something to read [above] it and something to touch [below]. It takes all the room
 * that they leave, but is never lower than [least]. Where large letters leave less, the page scrolls.
 */
@Composable
internal fun PicturePage(
    margin: Dp,
    spacing: Dp,
    least: Dp,
    above: @Composable () -> Unit,
    picture: @Composable () -> Unit,
    below: @Composable () -> Unit,
) {
    val scroll = rememberScrollState()
    val fade = Modifier.fadeUnderBars(
        { scroll.value.toFloat() },
        { (scroll.maxValue - scroll.value).toFloat() })
    Layout(
        contents = listOf(above, picture, below),
        modifier = Modifier
            .fillMaxSize()
            .then(fade)
            .verticalScroll(scroll)
            .pagePadding(vertical = margin),
    ) { (above, picture, below), constraints ->
        val gap = spacing.roundToPx()
        val upper = above.map { it.measure(constraints.copy(minHeight = 0)) }
        val lower = below.map { it.measure(constraints.copy(minHeight = 0)) }
        val taken = (upper + lower).sumOf { it.height + gap }
        // Inside the scroll the page is still the least height, so what is left of it is the picture's.
        val height = (constraints.minHeight - taken).coerceAtLeast(least.roundToPx())
        val middle = picture.map { it.measure(Constraints.fixed(constraints.maxWidth, height)) }
        layout(constraints.maxWidth, taken + height) {
            val items = upper + middle + lower
            val tops = items.runningFold(0) { top, item -> top + item.height + gap }
            items.zip(tops).forEach { (item, top) -> item.placeRelative(0, top) }
        }
    }
}
