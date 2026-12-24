package com.example.foldableui.feature.atlas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.example.foldableui.R
import com.example.foldableui.ui.components.PaperIconButton
import com.example.foldableui.ui.components.paperShadow
import com.example.foldableui.ui.fold.LocalPage
import com.example.foldableui.ui.fold.PageInsets
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Room around whatever the camera frames: for the figures and flags above it, and for the buttons beside it. */
private val SideClear = 62.dp
private val AboveClear = 108.dp
private val BelowClear = 30.dp
private val ButtonsClear = 74.dp

/** Pixels to a kilometre, before the density. */
private val Furthest = 24.dp
private val Closest = 250.dp
private const val ZOOM_STEP = 1.7f
private const val GLIDE_FRICTION = 2.4f

/** The folded map. It can be dragged and zoomed, and follows the boat again as soon as a stop is chosen. */
@Composable
internal fun MapPicture(atlas: AtlasState, modifier: Modifier = Modifier) {
    val insets = LocalPage.current
    val density = LocalDensity.current
    Box(
        modifier
            .clipToBounds()
            .onSizeChanged { atlas.port = density.viewport(it.toSize(), insets) }) {
        MapSheet(
            atlas,
            Modifier
                .fillMaxSize()
                .moving(atlas)
                .semantics { contentDescription = "Map of Kyoto" })
        Pieces(atlas)
        MapButtons(
            atlas,
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = insets.end + 12.dp, bottom = 12.dp)
                .unfoldIn(4)
        )
    }
}

private fun Density.viewport(size: Size, insets: PageInsets): Viewport {
    val clear = Rect(
        left = (insets.start + SideClear).toPx(),
        top = (insets.top + AboveClear).toPx(),
        right = size.width - (insets.end + ButtonsClear).toPx(),
        bottom = size.height - BelowClear.toPx(),
    )
    return Viewport(size, clear, Furthest.toPx()..Closest.toPx())
}

@Composable
private fun MapSheet(atlas: AtlasState, modifier: Modifier) {
    val sheet = Orime.sheet
    val colors = remember(sheet) { MapColors(sheet) }
    val map = remember { PrintedMap() }
    val style = Orime.type.small
    val measurer = rememberTextMeasurer()
    val names =
        remember(measurer, style) { mapNames.map { it to measurer.measure(it.text, style) } }
    val entrance = LocalEntrance.current
    val statusBar = LocalPage.current.top
    Canvas(modifier) {
        val drawing = MapDrawing(this, map, colors, atlas.camera, atlas.port)
        drawing.unfolding(Motion.Unfold.transform(entrance())) {
            drawing.sheet()
            drawing.names(names, statusBar.toPx())
            drawing.route(atlas.route, atlas.boat)
        }
    }
}

/**
 * Dragging, zooming with two fingers or a double tap, and gliding on after a quick drag, until the
 * next touch or until the camera is sent somewhere else.
 */
@Composable
private fun Modifier.moving(atlas: AtlasState): Modifier {
    val scope = rememberCoroutineScope()
    var glide by remember { mutableStateOf<Job?>(null) }
    fun glideOn(speed: Velocity) {
        val turns = atlas.turns
        glide = scope.launch {
            var last = Offset.Zero
            Animatable(Offset.Zero, Offset.VectorConverter)
                .animateDecay(Offset(speed.x, speed.y), exponentialDecay(GLIDE_FRICTION)) {
                    if (atlas.turns != turns || atlas.isTouring) return@animateDecay this@launch.cancel()
                    atlas.move(value - last, zoom = 1f, focus = Offset.Zero)
                    last = value
                }
        }
    }
    return this
        .pointerInput(atlas) { detectTapGestures(onDoubleTap = { atlas.zoom(ZOOM_STEP, it) }) }
        .pointerInput(atlas) {
            detectMapMoves(
                onStart = { glide?.cancel() },
                onMove = { focus, pan, zoom -> atlas.move(pan, zoom, focus) },
                onEnd = ::glideOn,
            )
        }
}

@Composable
private fun MapButtons(atlas: AtlasState, modifier: Modifier) {
    Column(modifier, Arrangement.spacedBy(8.dp)) {
        MapButton(R.drawable.ic_zoom_out_map, "The whole day", atlas::showWholeDay)
        MapButton(R.drawable.ic_add, "Closer") { atlas.zoom(ZOOM_STEP) }
        MapButton(R.drawable.ic_remove, "Further") { atlas.zoom(1f / ZOOM_STEP) }
    }
}

@Composable
private fun MapButton(icon: Int, label: String, onClick: () -> Unit) {
    val sheet = Orime.sheet
    PaperIconButton(
        icon,
        label,
        onClick,
        Modifier.paperShadow(ControlShape),
        container = if (sheet.isDark) sheet.line else sheet.raised,
        tint = sheet.onGround
    )
}
