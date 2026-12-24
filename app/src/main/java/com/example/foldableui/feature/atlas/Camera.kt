package com.example.foldableui.feature.atlas

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.lerp
import kotlin.math.min
import kotlin.math.pow

/**
 * The window onto the map: its [size], the part of it that is [clear] of buttons, bars and labels,
 * and how far it can [zoom], all in pixels.
 */
@Immutable
internal data class Viewport(
    val size: Size,
    val clear: Rect,
    val zoom: ClosedFloatingPointRange<Float>
)

/** Looks straight down at the map, with [centre] in the middle and [scale] pixels to a kilometre. */
@Immutable
internal data class Camera(val centre: Offset, val scale: Float) {

    fun project(place: Offset, port: Viewport): Offset = (place - centre) * scale + port.size.center

    fun placeAt(point: Offset, port: Viewport): Offset = (point - port.size.center) / scale + centre

    fun panned(by: Offset, port: Viewport): Camera = copy(centre = centre - by / scale).within(port)

    /** Whatever is at [focus] stays there. */
    fun zoomed(by: Float, focus: Offset, port: Viewport): Camera {
        val closer = copy(scale = (scale * by).coerceIn(port.zoom))
        return closer.copy(centre = centre + placeAt(focus, port) - closer.placeAt(focus, port))
            .within(port)
    }

    /** Never further out than the edge of the paper. */
    private fun within(port: Viewport): Camera = Camera(
        centre = Offset(
            centre.x.coerceIn(mapSheet.left, mapSheet.right),
            centre.y.coerceIn(mapSheet.top, mapSheet.bottom)
        ),
        scale = scale.coerceIn(port.zoom),
    )
}

/** Shows all of [area] in the clear part of the window, as large as possible. */
internal fun framing(area: Rect, port: Viewport): Camera {
    val scale =
        min(port.clear.width / area.width, port.clear.height / area.height).coerceIn(port.zoom)
    return Camera(area.center - (port.clear.center - port.size.center) / scale, scale)
}

/** Part of the way from one camera to another. Zooming by equal steps looks even, so the scales are not simply averaged. */
internal fun between(start: Camera, stop: Camera, share: Float): Camera =
    Camera(
        lerp(start.centre, stop.centre, share),
        start.scale * (stop.scale / start.scale).pow(share)
    )
