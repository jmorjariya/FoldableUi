package com.example.foldableui.feature.atlas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs

/** One finger drags the map and two zoom it. [onStart] is told of every touch, and [onEnd] gets the speed at which the last finger left. */
internal suspend fun PointerInputScope.detectMapMoves(
    onStart: () -> Unit,
    onMove: (focus: Offset, pan: Offset, zoom: Float) -> Unit,
    onEnd: (Velocity) -> Unit,
) = awaitEachGesture {
    awaitFirstDown(requireUnconsumed = false)
    onStart()
    val first = awaitMove() ?: return@awaitEachGesture
    val speed = VelocityTracker()
    var event = first
    var way = Offset.Zero
    while (event.changes.any { it.pressed }) {
        val pan = event.calculatePan()
        way += pan
        speed.addPosition(event.changes.first().uptimeMillis, way)
        onMove(event.calculateCentroid(useCurrent = true), pan, event.calculateZoom())
        event.changes.forEach { if (it.positionChanged()) it.consume() }
        event = awaitPointerEvent()
    }
    onEnd(speed.calculateVelocity())
}

/** The first event that is clearly meant to move or zoom, or null if the fingers are lifted or needed elsewhere before that. */
private suspend fun AwaitPointerEventScope.awaitMove(): PointerEvent? {
    var pan = Offset.Zero
    var zoom = 1f
    while (true) {
        val event = awaitPointerEvent()
        if (event.changes.any { it.isConsumed } || event.changes.none { it.pressed }) return null
        pan += event.calculatePan()
        zoom *= event.calculateZoom()
        val spreading = abs(1 - zoom) * event.calculateCentroidSize(useCurrent = false)
        if (pan.getDistance() > viewConfiguration.touchSlop || spreading > viewConfiguration.touchSlop) return event
    }
}
