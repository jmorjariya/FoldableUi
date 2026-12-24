package com.example.foldableui.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer

private const val SWAP_MILLIS = 620

/** Changes everything on screen at once, while a picture of how it was folds away into the crease. */
@Stable
class FoldSwap internal constructor(internal val layer: GraphicsLayer) {

    internal var before by mutableStateOf<ImageBitmap?>(null)
        private set

    internal val open = Animatable(0f)

    suspend fun change(apply: () -> Unit) {
        if (layer.size.width > 0 && layer.size.height > 0) before = layer.toImageBitmap()
        open.snapTo(1f)
        apply()
        open.animateTo(0f, tween(SWAP_MILLIS, easing = FastOutSlowInEasing))
        before = null
    }
}

@Composable
fun rememberFoldSwap(): FoldSwap {
    val layer = rememberGraphicsLayer()
    return remember(layer) { FoldSwap(layer) }
}

/** Draws [content], and on top of it whatever [swap] is folding away. */
@Composable
fun FoldSwapHost(swap: FoldSwap, crease: Crease, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent {
                swap.layer.record { this@drawWithContent.drawContent() }
                drawLayer(swap.layer)
            },
    ) { content() }
    val before = swap.before ?: return
    Canvas(
        Modifier
            .fillMaxSize()
            .openFromCrease(crease, Color.Black) { swap.open.value }) {
        drawImage(
            before
        )
    }
}
