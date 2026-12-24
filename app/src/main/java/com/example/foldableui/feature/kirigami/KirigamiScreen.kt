package com.example.foldableui.feature.kirigami

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.app.StatusBarOver
import com.example.foldableui.ui.components.DogEarShape
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.FoldTabs
import com.example.foldableui.ui.components.PaperIconButton
import com.example.foldableui.ui.components.PleatSlider
import com.example.foldableui.ui.components.SheetPanel
import com.example.foldableui.ui.components.drawEar
import com.example.foldableui.ui.components.isPageFullWidth
import com.example.foldableui.ui.components.paperShadow
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.fold.rememberHingeAngle
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.Replacing
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.OnSheet
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.Sheet
import com.example.foldableui.ui.theme.SmallRadius
import com.example.foldableui.ui.theme.colors
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val foldings = listOf(6, 8, 12)
private val papers =
    listOf(Sheet.Violet, Sheet.Vermilion, Sheet.Cobalt, Sheet.Pine, Sheet.Marigold, Sheet.Plum)

/** What the packet and its tools take up under the opened sheet on a phone, dock included. */
private val TableHeight = 470.dp
private val sheetShare = 0.42f..0.52f
private const val OPEN_MILLIS = 1_100

/** Folded paper to cut on one page, and what it opens to on the other. The whole window takes the colour of the paper. */
@Composable
fun KirigamiScreen(kirigami: KirigamiState, onPaper: (Sheet) -> Unit) {
    val coloured = Orime.sheet.colourSideUp()
    val angle by rememberHingeAngle()
    LaunchedEffect(angle) { angle?.let(kirigami::bend) }
    StatusBarOver(if (isPageFullWidth) coloured.ground else null)
    FoldPages(
        first = { SheetPanel({ coloured.ground }) { OnSheet(coloured) { OpenedPage(kirigami) } } },
        second = { CuttingPage(kirigami, onPaper) },
        share = (1f - TableHeight / LocalFold.current.window.height).coerceIn(sheetShare),
    )
}

@Composable
private fun OpenedPage(kirigami: KirigamiState) {
    if (hasWidePages) {
        Row(Modifier
            .fillMaxSize()
            .pagePadding(vertical = 16.dp), Arrangement.spacedBy(28.dp)) {
            Column(Modifier
                .weight(1f)
                .fillMaxHeight(), Arrangement.SpaceBetween) {
                SheetTitle(kirigami)
                OpenControl(kirigami)
            }
            OpenedSheet(kirigami, Modifier
                .weight(1f)
                .fillMaxHeight())
        }
    } else {
        Column(Modifier
            .fillMaxSize()
            .pagePadding(vertical = 14.dp), Arrangement.spacedBy(10.dp)) {
            SheetTitle(kirigami)
            OpenedSheet(kirigami, Modifier
                .weight(1f)
                .fillMaxWidth())
            OpenControl(kirigami)
        }
    }
}

@Composable
private fun SheetTitle(kirigami: KirigamiState) {
    Column(Modifier.unfoldIn(1)) {
        Replacing(kirigami.design.name) {
            FittingText(
                it,
                Orime.type.title,
                Modifier.semantics { heading() })
        }
        Replacing(kirigami.design.summary) {
            Text(
                it,
                color = Orime.sheet.onGroundSoft,
                style = Orime.type.label
            )
        }
    }
}

/** Pulls the sheet open by hand, or all the way at the touch of a button. */
@Composable
private fun OpenControl(kirigami: KirigamiState) {
    val scope = rememberCoroutineScope()
    var folding by remember { mutableStateOf<Job?>(null) }
    val target = if (kirigami.open > 0.5f) 0f else 1f
    Row(
        Modifier
            .fillMaxWidth()
            .unfoldIn(3),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically
    ) {
        PaperIconButton(
            icon = R.drawable.ic_unfold_more,
            label = if (target == 0f) "Fold it up" else "Open it",
            onClick = {
                folding?.cancel()
                folding = scope.launch {
                    animate(
                        kirigami.open,
                        target,
                        0f,
                        tween(OPEN_MILLIS, easing = FastOutSlowInEasing)
                    ) { value, _ -> kirigami.pullOpen(value) }
                }
            },
            container = Orime.sheet.line,
        )
        PleatSlider(
            value = kirigami.open,
            onValueChange = {
                folding?.cancel()
                kirigami.pullOpen(it)
            },
            label = "Opened",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CuttingPage(kirigami: KirigamiState, onPaper: (Sheet) -> Unit) {
    if (hasWidePages) {
        Row(Modifier
            .fillMaxSize()
            .pagePadding(vertical = 14.dp), Arrangement.spacedBy(28.dp)) {
            Workplace(kirigami, Modifier
                .weight(1f)
                .fillMaxHeight())
            Column(Modifier.weight(1f), Arrangement.spacedBy(16.dp)) {
                LayerTabs(kirigami)
                Hint()
                Papers(kirigami.sheet, onPaper)
            }
        }
    } else {
        Column(Modifier
            .fillMaxSize()
            .pagePadding(vertical = 12.dp), Arrangement.spacedBy(8.dp)) {
            LayerTabs(kirigami)
            Hint()
            Workplace(kirigami, Modifier
                .weight(1f)
                .fillMaxWidth())
            Papers(kirigami.sheet, onPaper)
        }
    }
}

@Composable
private fun LayerTabs(kirigami: KirigamiState) = FoldTabs(
    options = foldings.map { "$it layers" },
    selected = foldings.indexOf(kirigami.design.layers),
    onSelect = { kirigami.fold(foldings[it]) },
    modifier = Modifier.unfoldIn(2),
)

@Composable
private fun Hint() = Text(
    text = "Drag to cut, tap to punch a hole",
    modifier = Modifier
        .fillMaxWidth()
        .unfoldIn(3),
    color = Orime.sheet.onGroundSoft,
    textAlign = TextAlign.Center,
    style = Orime.type.label,
)

/** The packet stands on its tip, which leaves both lower corners free for the tools. */
@Composable
private fun Workplace(kirigami: KirigamiState, modifier: Modifier) {
    Box(modifier.unfoldIn(3)) {
        CuttingTable(kirigami, Modifier.fillMaxSize())
        Row(Modifier.align(Alignment.BottomStart), Arrangement.spacedBy(8.dp)) {
            Tool(R.drawable.ic_undo, "Undo", kirigami::undo, kirigami.canUndo)
            Tool(R.drawable.ic_redo, "Redo", kirigami::redo, kirigami.canRedo)
        }
        Row(Modifier.align(Alignment.BottomEnd), Arrangement.spacedBy(8.dp)) {
            Tool(
                R.drawable.ic_draft,
                "New sheet",
                kirigami::newSheet,
                enabled = kirigami.design.cuts.isNotEmpty()
            )
            Tool(R.drawable.ic_ac_unit, "Another pattern", kirigami::nextPattern)
        }
    }
}

@Composable
private fun Tool(icon: Int, label: String, onClick: () -> Unit, enabled: Boolean = true) =
    PaperIconButton(
        icon,
        label,
        onClick,
        Modifier.paperShadow(ControlShape),
        container = Orime.sheet.raised,
        enabled = enabled
    )

@Composable
private fun Papers(chosen: Sheet, onChoose: (Sheet) -> Unit) {
    Row(Modifier
        .fillMaxWidth()
        .unfoldIn(4)
        .selectableGroup(), Arrangement.SpaceBetween) {
        papers.forEach { sheet ->
            Paper(sheet, sheet == chosen) {
                if (sheet != chosen) onChoose(
                    sheet
                )
            }
        }
    }
}

/** A small square of the paper. More of its corner is turned over when it is the one in use. */
@Composable
private fun Paper(sheet: Sheet, isChosen: Boolean, onChoose: () -> Unit) {
    val colors = sheet.colors(Orime.sheet.isDark)
    val ear by animateDpAsState(if (isChosen) 22.dp else 10.dp, Motion.settle(), label = "ear")
    Box(
        modifier = Modifier
            .size(48.dp)
            .selectable(isChosen, role = Role.RadioButton, onClick = onChoose)
            .semantics { contentDescription = "${sheet.name} paper" }
            .padding(4.dp)
            .drawWithContent {
                drawContent()
                drawEar(ear.toPx(), colors.back)
            }
            .background(colors.front, DogEarShape(SmallRadius, ear)),
    )
}
