package com.example.foldableui.ui.paper

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.Sheet
import com.example.foldableui.ui.theme.colors
import com.example.foldableui.ui.theme.lerp
import com.example.foldableui.ui.theme.undyed

/** A figure in plain paper that takes on its colour, and folds itself afresh, when it is chosen. */
@Composable
fun DyedFigure(figure: PaperFigure, sheet: Sheet, isDyed: Boolean, modifier: Modifier = Modifier) {
    val paper = Orime.paper
    val dyed = remember(sheet, paper) { sheet.colors(paper.isDark) }
    val plain = remember(dyed) { dyed.undyed(paper) }
    val dye by animateFloatAsState(if (isDyed) 1f else 0f, Motion.settle(), label = "dye")
    val fold = rememberRefold(isDyed)
    FoldedPaper(figure, modifier, colors = lerp(plain, dyed, dye)) { fold.value }
}

/** Closes the figure into a packet and opens it again each time [isActive] becomes true after the first frame. */
@Composable
internal fun rememberRefold(isActive: Boolean): Animatable<Float, *> {
    val fold = remember { Animatable(1f) }
    var wasActive by remember { mutableStateOf(isActive) }
    LaunchedEffect(isActive) {
        val isNew = isActive && !wasActive
        wasActive = isActive
        if (isNew) fold.snapTo(PACKED)
        // Also when it has just lost its turn: it may still have been half closed.
        fold.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 220f))
    }
    return fold
}
