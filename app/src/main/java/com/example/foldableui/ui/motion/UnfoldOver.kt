package com.example.foldableui.ui.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Shows [under], and folds [over] open on top of it for as long as there is an [item]. What lies
 * underneath is only there while it can be seen, so it has to keep its state somewhere else.
 */
@Composable
fun <T : Any> UnfoldOver(
    item: T?,
    shade: Color,
    under: @Composable () -> Unit,
    over: @Composable (T) -> Unit
) {
    val open = animateFloatAsState(
        targetValue = if (item != null) 1f else 0f,
        animationSpec = tween(Motion.UNFOLD_MILLIS, easing = Motion.Unfold),
        label = "open",
    )
    val showsUnder by remember { derivedStateOf { open.value < 1f } }
    val showsOver by remember { derivedStateOf { open.value > 0f } }
    // The last one stays on the page while it folds shut.
    var last by remember { mutableStateOf(item) }
    if (item != null && item != last) last = item
    Box(Modifier.fillMaxSize()) {
        if (showsUnder) Box(Modifier
            .fillMaxSize()
            .coveredBy(shade) { open.value }) { under() }
        val shown = last
        if (showsOver && shown != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .openFromCrease(Crease(0.5f, isVertical = false), shade) { open.value }) {
                over(
                    shown
                )
            }
        }
    }
}
