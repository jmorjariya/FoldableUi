package com.example.foldableui.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.SheetPanel
import com.example.foldableui.ui.components.drawEar
import com.example.foldableui.ui.components.isPageFullWidth
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.paper.FigureShadow
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.colors
import com.example.foldableui.ui.theme.lerp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.floor
import kotlin.math.sin

/**
 * Leads to every sheet. The large one can be swiped through, refolding from figure to figure; the
 * swatches open a screen directly.
 */
@Composable
fun PackScreen(onOpen: (Destination) -> Unit) {
    val pager = rememberPagerState { Destination.packed.size }
    val scope = rememberCoroutineScope()
    fun open(destination: Destination) {
        scope.launch { pager.scrollToPage(Destination.packed.indexOf(destination)) }
        onOpen(destination)
    }
    FoldPages(
        first = { LargeSheet(pager, ::open) },
        second = { SwatchPage(position = pager::position, onOpen = ::open) },
    )
}

/** Where the pager is, counted in sheets: 2.5 is half way between the third and the fourth. */
private val PagerState.position: Float
    get() = (currentPage + currentPageOffsetFraction).coerceIn(0f, pageCount - 1f)

@Composable
private fun LargeSheet(pager: PagerState, onOpen: (Destination) -> Unit) {
    val dark = Orime.paper.isDark
    val sheets = remember(dark) { Destination.packed.map { it.sheet.colors(dark) } }
    fun blend(position: Float) = floor(position).toInt().let { left ->
        lerp(sheets[left], sheets[(left + 1).coerceAtMost(sheets.lastIndex)], position - left)
    }

    val settled = sheets[pager.currentPage]
    if (isPageFullWidth) StatusBarOver(settled.front) else StatusBarOver(null)
    SheetPanel(color = { blend(pager.position).front }) {
        RefoldingFigure(
            pager = pager,
            modifier = Modifier
                .align(BiasAlignment(0f, FIGURE_BIAS))
                .fillMaxWidth(SHARE_OF_WIDTH)
                .fillMaxHeight(SHARE_OF_HEIGHT),
        )
        HorizontalPager(
            pager,
            Modifier.fillMaxSize(),
            key = { Destination.packed[it].name }) { page ->
            SheetPage(Destination.packed[page], pager, page, onOpen)
        }
        Ear(pager, sheets.map { it.back })
    }
}

private const val FIGURE_BIAS = -0.3f

/** The figure takes most of a tall sheet's width, but leaves room for the caption on a wide one. */
private const val SHARE_OF_WIDTH = 0.82f
private const val SHARE_OF_HEIGHT = 0.6f
private const val TILT = 10f

/** One piece of paper that closes between two sheets and opens again as the next figure. */
@Composable
private fun RefoldingFigure(pager: PagerState, modifier: Modifier) {
    val dark = Orime.paper.isDark
    val sheets = remember(dark) { Destination.packed.map { it.sheet.colors(dark).turnedOver() } }
    val left by remember {
        derivedStateOf {
            floor(pager.position).toInt().coerceAtMost(sheets.lastIndex - 1)
        }
    }
    val entrance = LocalEntrance.current
    val isArriving by remember { derivedStateOf { entrance() < 1f } }
    val from = if (isArriving) Figures.Square else Destination.packed[left].figure
    val to =
        if (isArriving) Destination.packed[pager.currentPage].figure else Destination.packed[left + 1].figure
    val colors by remember(sheets) {
        derivedStateOf {
            lerp(
                sheets[left],
                sheets[left + 1],
                pager.position - left
            )
        }
    }
    val progress = { if (isArriving) entrance() else pager.position - left }
    Box(modifier.graphicsLayer {
        rotationZ = TILT * sin((pager.position - left) * PI.toFloat() * 2)
    }) {
        FigureShadow(to, Modifier.fillMaxSize(), colors.shadow, from, progress = progress)
        FoldedPaper(to, Modifier.fillMaxSize(), colors, from, progress = progress)
    }
}

@Composable
private fun SheetPage(
    destination: Destination,
    pager: PagerState,
    page: Int,
    onOpen: (Destination) -> Unit
) {
    val ink = destination.sheet.colors(Orime.paper.isDark).onFront
    Box(
        Modifier
            .fillMaxSize()
            .clickable(onClickLabel = "Open", role = Role.Button) { onOpen(destination) }
            .graphicsLayer {
                alpha = 1f - ((pager.position - page).absoluteValue * 2).coerceAtMost(1f)
            }
            .pagePadding(),
        Alignment.BottomStart,
    ) {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
            FittingText(
                destination.title,
                Orime.type.display,
                Modifier.semantics { heading() },
                color = ink
            )
            Text(
                destination.blurb,
                Modifier.widthIn(max = 320.dp),
                color = ink,
                style = Orime.type.body.copy(lineBreak = LineBreak.Heading)
            )
        }
    }
}

/** The folded corner that says the sheet opens something. */
@Composable
private fun BoxScope.Ear(pager: PagerState, backs: List<Color>) {
    if (isPageFullWidth) return
    Box(
        Modifier
            .matchParentSize()
            .drawWithContent {
                drawEar(EarSize.toPx(), backs[pager.currentPage])
            },
    )
}

private val EarSize = 44.dp
