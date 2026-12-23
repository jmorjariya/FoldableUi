package com.example.foldableui.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.ui.components.PageTitle
import com.example.foldableui.ui.components.PaperIconButton
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.paper.FoldedPaper

/** Stands in for a screen that has not been folded yet. */
@Composable
internal fun BlankSheet(destination: Destination, onBack: () -> Unit) {
    Box(Modifier.fillMaxSize().pagePadding()) {
        if (destination.isImmersive) {
            PaperIconButton(R.drawable.ic_arrow_back, "Back", onBack)
        }
        FoldedPaper(destination.figure, Modifier.align(Alignment.Center).size(220.dp).unfoldIn(1))
        PageTitle(destination.title, destination.blurb, Modifier.align(Alignment.BottomStart).unfoldIn(2))
    }
}
