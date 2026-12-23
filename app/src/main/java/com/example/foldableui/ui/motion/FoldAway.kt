package com.example.foldableui.ui.motion

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

private const val EDGE_ON = 90f

/** Folds content up and out of sight as [away] goes from 0 to 1, without giving up its space. */
fun Modifier.foldAway(away: () -> Float): Modifier = graphicsLayer {
    val gone = away()
    alpha = 1f - gone
    rotationX = EDGE_ON * gone
    translationY = -size.height / 2 * gone
}
