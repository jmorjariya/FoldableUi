package com.example.foldableui.ui.components

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription

/**
 * Lets a finger set [value] by tapping or dragging along the width of whatever this is on, and a
 * screen reader do the same. [onMove] gets a share of the width from 0 to 1.
 */
@Composable
fun Modifier.slideAlong(
    value: Float,
    label: String,
    valueText: String,
    onHold: (Boolean) -> Unit = {},
    onMove: (Float) -> Unit,
): Modifier {
    val move by rememberUpdatedState { target: Float -> onMove(target.coerceIn(0f, 1f)) }
    return this
        .pointerInput(Unit) { detectTapGestures { move(it.x / size.width) } }
        .pointerInput(Unit) { detectSlide(onHold) { move(it) } }
        .progressSemantics(value.coerceIn(0f, 1f))
        .semantics {
            contentDescription = label
            stateDescription = valueText
            setProgress { move(it); true }
        }
}

private suspend fun PointerInputScope.detectSlide(onHold: (Boolean) -> Unit, onMove: (Float) -> Unit) =
    detectHorizontalDragGestures(
        onDragStart = { onHold(true) },
        onDragEnd = { onHold(false) },
        onDragCancel = { onHold(false) },
    ) { change, _ ->
        change.consume()
        onMove(change.position.x / size.width)
    }
