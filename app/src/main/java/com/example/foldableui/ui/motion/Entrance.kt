package com.example.foldableui.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer

const val ENTRANCE_MILLIS = 900
private const val ITEM_MILLIS = 460f
private const val STAGGER_MILLIS = 40f
private const val FOLDED_DEGREES = -72f
private const val CAMERA_DISTANCE = 16f

/** Share of the opening after which a flap is fully opaque; it only fades while nearly edge-on. */
private const val FADE_SHARE = 0.35f

/** How far the current screen's entrance has got, from 0 to 1. Read it while drawing, not composing. */
internal val LocalEntrance = compositionLocalOf { { 1f } }

/**
 * Plays once when a screen is first opened, never again when it is scrolled, refolded or returned to.
 * With system animations off it finishes on the first frame.
 */
@Composable
fun ScreenEntrance(content: @Composable () -> Unit) {
    var played by rememberSaveable { mutableStateOf(false) }
    val clock = remember { Animatable(if (played) 1f else 0f) }
    LaunchedEffect(Unit) {
        clock.animateTo(1f, tween(ENTRANCE_MILLIS, easing = LinearEasing))
        played = true
    }
    CompositionLocalProvider(
        LocalEntrance provides remember(clock) { { clock.value } },
        content = content
    )
}

/** Lets a new [item] on an open page unfold as a screen does. The first one comes in with the screen itself. */
@Composable
fun ItemEntrance(item: Any?, content: @Composable () -> Unit) {
    val screen = LocalEntrance.current
    val clock = remember { Animatable(1f) }
    var arrived by remember { mutableStateOf(item) }
    LaunchedEffect(item) {
        if (item == arrived) return@LaunchedEffect
        clock.snapTo(0f)
        arrived = item
        clock.animateTo(1f, tween(ENTRANCE_MILLIS, easing = LinearEasing))
    }
    val entrance =
        remember(item, screen) { { if (item == arrived) minOf(screen(), clock.value) else 0f } }
    CompositionLocalProvider(LocalEntrance provides entrance, content = content)
}

/** Progress of the [index]th item, from folded (0) to flat (1), when the entrance is at [clock]. */
internal fun entranceProgress(clock: Float, index: Int): Float {
    val latestStart = ENTRANCE_MILLIS - ITEM_MILLIS
    val start = (index * STAGGER_MILLIS).coerceAtMost(latestStart)
    val elapsed = (clock * ENTRANCE_MILLIS - start) / ITEM_MILLIS
    return Motion.Unfold.transform(elapsed.coerceIn(0f, 1f))
}

/** Opens like a flap hinged at the top while the screen enters. Only draws, so nothing around it moves. */
@Composable
fun Modifier.unfoldIn(index: Int = 0): Modifier {
    val clock = LocalEntrance.current
    return graphicsLayer {
        val open = entranceProgress(clock(), index)
        alpha = (open / FADE_SHARE).coerceAtMost(1f)
        rotationX = FOLDED_DEGREES * (1f - open)
        cameraDistance = CAMERA_DISTANCE
        transformOrigin = TransformOrigin(0.5f, 0f)
    }
}
