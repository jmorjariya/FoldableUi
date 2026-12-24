package com.example.foldableui.feature.mail

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.foldableui.ui.motion.Crease
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.openFromCrease
import com.example.foldableui.ui.theme.Orime
import kotlinx.coroutines.launch
import kotlin.math.abs

/** How far a row has to be folded before it stays folded. */
private const val PAST_THE_MIDDLE = 0.5f

/** Dragging sideways folds the row in half like the letter it is. Folded past the middle, it is put away. */
@Composable
internal fun Modifier.foldAwayToArchive(onArchive: () -> Unit): Modifier {
    val shade = Orime.sheet.shadow
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dragged = remember { Animatable(0f) }
    val width = remember { floatArrayOf(1f) }
    val drag = rememberDraggableState { delta ->
        scope.launch { dragged.snapTo((dragged.value + delta / width[0]).coerceIn(-1f, 1f)) }
    }
    return this
        .onSizeChanged { width[0] = it.width.toFloat().coerceAtLeast(1f) }
        .draggable(drag, Orientation.Horizontal, onDragStopped = {
            if (abs(dragged.value) > PAST_THE_MIDDLE) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                dragged.animateTo(if (dragged.value > 0f) 1f else -1f, Motion.crisp())
                onArchive()
            } else {
                dragged.animateTo(0f, Motion.settle())
            }
        })
        .openFromCrease(
            Crease(position = 0.5f, isVertical = true),
            shade
        ) { 1f - abs(dragged.value) }
}
