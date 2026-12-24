package com.example.foldableui.feature.kitchen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.foldableui.app.StatusBarOver
import com.example.foldableui.ui.components.FoldTabs
import com.example.foldableui.ui.components.PageTitle
import com.example.foldableui.ui.components.SheetPanel
import com.example.foldableui.ui.components.TitleLine
import com.example.foldableui.ui.components.isPageFullWidth
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.LocalPage
import com.example.foldableui.ui.fold.Page
import com.example.foldableui.ui.fold.PageMargin
import com.example.foldableui.ui.fold.WideColumns
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.motion.UnfoldOver
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.theme.OnSheet
import com.example.foldableui.ui.theme.Orime

/** What a whole step takes up under the timer on a phone, dock included. The timer gets the rest. */
private val StepHeight = 492.dp
private const val LEAST_TIMER = 0.3f
private const val MOST_TIMER = 0.5f

/** Beside the recipe the timer is this high, unless that is more than its share of a low page. */
private val TimerHeight = 330.dp
private const val TIMER_SHARE = 0.6f

/**
 * A recipe to cook from. The time stands on a coloured sheet: the upper half of a tabletop, where it
 * can be read from across the kitchen, while everything to touch lies flat on the counter.
 */
@Composable
fun KitchenScreen(kitchen: KitchenState) {
    val coloured = Orime.sheet.colourSideUp()
    val height = LocalFold.current.window.height
    val leastTimer = (LEAST_TIMER * LocalDensity.current.fontScale).coerceAtMost(MOST_TIMER)
    StatusBarOver(if (isPageFullWidth) coloured.ground else null)
    Box(if (kitchen.isRunning) Modifier.keepScreenOn() else Modifier) {
        FoldPages(
            first = { SheetPanel({ coloured.ground }) { OnSheet(coloured) { TimePage(kitchen) } } },
            second = { CounterPage(kitchen) },
            share = (1f - StepHeight / height).coerceIn(leastTimer, MOST_TIMER),
        )
    }
}

@Composable
private fun TimePage(kitchen: KitchenState) = when {
    !isPageFullWidth -> CookingPanel(kitchen)
    hasWidePages -> WideTimerPanel(kitchen)
    else -> TimerPanel(kitchen)
}

@Composable
private fun CounterPage(kitchen: KitchenState) = when {
    !isPageFullWidth -> RecipePage(kitchen)
    hasWidePages -> WideCounterPage(kitchen)
    else -> SmallCounterPage(kitchen)
}

@Composable
private fun TimerPanel(kitchen: KitchenState) {
    Column(Modifier
        .fillMaxSize()
        .pagePadding(vertical = 14.dp)) {
        TitleLine(kitchen.recipe.name, kitchen.ready, Orime.type.heading, Modifier.unfoldIn(0))
        TimerView(kitchen, Modifier
            .weight(1f)
            .fillMaxWidth()
            .unfoldIn(1))
    }
}

/** The step in letters that can be read from a distance, beside its time. */
@Composable
private fun WideTimerPanel(kitchen: KitchenState) {
    Row(
        Modifier
            .fillMaxSize()
            .pagePadding(28.dp, 20.dp),
        Arrangement.spacedBy(28.dp),
        Alignment.CenterVertically
    ) {
        Column(Modifier
            .weight(1f)
            .unfoldIn(0), Arrangement.spacedBy(10.dp)) {
            Text("${kitchen.recipe.name}, ${kitchen.ready}", style = Orime.type.label)
            StepWords(kitchen, title = Orime.type.display, text = Orime.type.title)
        }
        TimerView(kitchen, Modifier
            .weight(1f)
            .unfoldIn(1))
    }
}

/** Beside the recipe there is room for the whole step on the coloured sheet, with its buttons near the thumb. */
@Composable
private fun CookingPanel(kitchen: KitchenState) {
    BoxWithConstraints {
        val wholePage = maxHeight - PageMargin * 2
        Page {
            Column(Modifier.heightIn(min = wholePage), Arrangement.SpaceBetween) {
                TimerView(
                    kitchen,
                    Modifier
                        .fillMaxWidth()
                        .height(min(TimerHeight, wholePage * TIMER_SHARE))
                        .unfoldIn(0)
                )
                CookingStep(kitchen, Modifier.unfoldIn(2))
            }
        }
    }
}

/** On a small page the step and the ingredients take turns. */
@Composable
private fun SmallCounterPage(kitchen: KitchenState) {
    Column(Modifier.fillMaxSize()) {
        FoldTabs(
            options = listOf("Cooking", "Ingredients"),
            selected = if (kitchen.showsIngredients) 1 else 0,
            onSelect = { kitchen.showsIngredients = it == 1 },
            modifier = Modifier
                .padding(start = PageMargin, top = 10.dp, end = PageMargin)
                .unfoldIn(2),
        )
        CompositionLocalProvider(LocalPage provides LocalPage.current.copy(top = 0.dp)) {
            UnfoldOver(
                item = Unit.takeIf { kitchen.showsIngredients },
                shade = Orime.sheet.shadow,
                under = { Page(above = 8.dp) { CookingStep(kitchen, Modifier.unfoldIn(3)) } },
                over = { Page(Modifier.background(Orime.sheet.ground)) { Ingredients(kitchen) } },
            )
        }
    }
}

@Composable
private fun WideCounterPage(kitchen: KitchenState) = WideColumns(
    first = {
        Page {
            StepMarks(kitchen, Modifier.unfoldIn(2))
            StepControls(kitchen, Modifier.unfoldIn(3))
        }
    },
    second = { Page { Ingredients(kitchen) } },
)

@Composable
private fun RecipePage(kitchen: KitchenState) {
    Page {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PageTitle(
                kitchen.recipe.name,
                "${kitchen.recipe.detail}, ${kitchen.ready}",
                Modifier
                    .weight(1f)
                    .unfoldIn(1)
            )
            FoldedPaper(Figures.Aubergine, Modifier
                .size(140.dp)
                .unfoldIn(2))
        }
        Ingredients(kitchen)
    }
}
