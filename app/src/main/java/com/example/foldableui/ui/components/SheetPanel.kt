package com.example.foldableui.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.LocalPage
import com.example.foldableui.ui.fold.PageInsets
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.paper.Creases
import com.example.foldableui.ui.paper.creased
import com.example.foldableui.ui.theme.CardShape

/** Space between a panel and the edges of its page when it lies beside another one. */
val PanelMargin = 14.dp

/** True where one page spans the whole window, so artwork on the first page can run off its edges. */
val isPageFullWidth: Boolean
    @Composable get() = LocalFold.current.spread !is Spread.Facing

/**
 * A page with a [background] of its own. Alone in the window it runs off every edge. Beside another
 * page it is a card instead, so the status bar never has to cross two colours at once.
 */
@Composable
fun PagePanel(
    modifier: Modifier = Modifier,
    background: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bleeds = isPageFullWidth
    val paper =
        if (bleeds) Modifier else Modifier
            .pagePadding(PanelMargin, PanelMargin)
            .paperShadow()
            .clip(CardShape)
    Box(modifier
        .fillMaxSize()
        .then(paper)
        .then(background)) {
        CompositionLocalProvider(LocalPage provides if (bleeds) LocalPage.current else PageInsets()) { content() }
    }
}

/** A page filled with one coloured sheet. */
@Composable
fun SheetPanel(
    color: () -> Color,
    modifier: Modifier = Modifier,
    creases: Creases = Creases.Fan,
    content: @Composable BoxScope.() -> Unit,
) = PagePanel(modifier, Modifier.creased(creases, color = color), content)
