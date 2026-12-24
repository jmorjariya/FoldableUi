package com.example.foldableui.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** A line of text that gives way to the next one: it leaves upwards while the new one rises into its place. */
@Composable
fun <T> Replacing(value: T, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    AnimatedContent(
        targetState = value,
        modifier = modifier,
        transitionSpec = {
            // Without a clip, a longer text is not cut off while the box still grows to its width.
            slideInVertically(Motion.glide()) { it / 2 } + fadeIn(Motion.settle()) togetherWith
                    slideOutVertically(Motion.glide()) { -it / 2 } + fadeOut(Motion.crisp()) using SizeTransform(
                clip = false
            )
        },
        label = "replacing",
    ) { content(it) }
}
