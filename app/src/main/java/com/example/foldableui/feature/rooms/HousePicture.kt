package com.example.foldableui.feature.rooms

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.drawMoon
import com.example.foldableui.ui.paper.drawStars
import com.example.foldableui.ui.theme.Orime
import kotlin.math.roundToInt

/** Dragging across the whole picture turns the house by this much, in radians. */
private const val TURN_ACROSS = 3.4f
private const val FRICTION = 2.2f

/** With everything switched off at once, the lamps go out one after the other. */
private const val LAMP_MILLIS = 380
private const val LAMP_DELAY = 110

/** Stars, and a moon in the corner that no numbers are written on. */
@Composable
internal fun Night(modifier: Modifier = Modifier) {
    val sheet = Orime.sheet
    val colors = remember(sheet) { HouseColors(sheet) }
    val path = remember { Path() }
    val entrance = LocalEntrance.current
    Canvas(modifier) {
        val shown = entrance().coerceIn(0f, 1f)
        val radius = 15.dp.toPx()
        drawStars(path, Size(size.width, size.height * 0.5f), Color.White, shown * 0.6f)
        drawMoon(
            path,
            Offset(size.width - radius * 1.2f, radius * 1.4f),
            radius,
            colors.flame,
            colors.night,
            shown
        )
    }
}

/** The house as a paper model. Touching a room chooses it, and dragging turns the house around. */
@Composable
internal fun HousePicture(rooms: RoomsState, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val choose = { room: Room ->
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        rooms.chosen = room
    }
    Box(
        modifier
            .semantics { contentDescription = "The house" }
            .pointerInput(rooms) {
                detectTapGestures { place ->
                    PlanView(
                        rooms.turn,
                        Rect(Offset.Zero, size.toSize())
                    ).roomAt(place)?.let(choose)
                }
            }
            .turning(rooms),
    ) {
        House(rooms, Modifier.fillMaxSize())
        RoomTargets(rooms, choose)
    }
}

@Composable
private fun House(rooms: RoomsState, modifier: Modifier) {
    val sheet = Orime.sheet
    val colors = remember(sheet) { HouseColors(sheet) }
    val entrance = LocalEntrance.current
    val lights = Room.entries.map { room -> lightOf(room, rooms) }
    val lifts = Room.entries.map { room ->
        animateFloatAsState(if (room == rooms.chosen) 1f else 0f, Motion.settle(), label = "lift")
    }
    val path = remember { Path() }
    Canvas(modifier) {
        // The walls fold up first, and then the lamps come on.
        val opened = Motion.Unfold.transform(entrance())
        val lit = (opened * 2f - 1f).coerceAtLeast(0f)
        val view = PlanView(rooms.turn, Rect(Offset.Zero, size))
        HouseDrawing(this, path, view, colors, rise = opened).draw(
            light = { lights[it.ordinal].value * lit },
            lift = { lifts[it.ordinal].value.coerceAtLeast(0f) * opened },
        )
    }
}

@Composable
private fun lightOf(room: Room, rooms: RoomsState): State<Float> {
    val target = rooms.settings.getValue(room).lamp.light
    val wait = if (rooms.before != null && target == 0f) room.ordinal * LAMP_DELAY else 0
    return animateFloatAsState(target, tween(LAMP_MILLIS, wait), label = "light")
}

/** Turns with the finger, and for a moment longer when it lets go. The next touch stops it. */
@Composable
private fun Modifier.turning(rooms: RoomsState): Modifier {
    var width by remember { mutableIntStateOf(1) }
    var isGliding by remember { mutableStateOf(false) }
    val state = rememberDraggableState { rooms.turn -= it / width * TURN_ACROSS }
    return this
        .onSizeChanged { width = it.width }
        .draggable(
            state = state,
            orientation = Orientation.Horizontal,
            startDragImmediately = isGliding,
            onDragStopped = { velocity ->
                isGliding = true
                try {
                    state.glide(velocity)
                } finally {
                    isGliding = false
                }
            },
        )
}

private suspend fun DraggableState.glide(velocity: Float) = drag {
    var last = 0f
    AnimationState(initialValue = 0f, initialVelocity = velocity).animateDecay(
        exponentialDecay(
            FRICTION
        )
    ) {
        dragBy(value - last)
        last = value
    }
}

/** The same rooms for a screen reader, each where it is in the picture. Touches go to the picture itself. */
@Composable
private fun RoomTargets(rooms: RoomsState, onChoose: (Room) -> Unit) {
    Layout(
        content = {
            Room.entries.forEach { room ->
                val lamp = if (rooms.settings.getValue(room).lamp.isOn) "on" else "off"
                Box(
                    Modifier.semantics {
                        contentDescription = "${room.label}, lamp $lamp"
                        selected = room == rooms.chosen
                        onClick { onChoose(room); true }
                    },
                )
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) { targets, constraints ->
        val size = IntSize(constraints.maxWidth, constraints.maxHeight)
        layout(size.width, size.height) {
            val view = PlanView(
                rooms.turn,
                Rect(Offset.Zero, Size(size.width.toFloat(), size.height.toFloat()))
            )
            targets.zip(Room.entries).forEach { (target, room) ->
                val bounds = view.bounds(room)
                target.measure(
                    Constraints.fixed(
                        bounds.width.roundToInt(),
                        bounds.height.roundToInt()
                    )
                )
                    .place(bounds.left.roundToInt(), bounds.top.roundToInt())
            }
        }
    }
}
