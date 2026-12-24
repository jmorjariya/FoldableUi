package com.example.foldableui.feature.rooms

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.util.lerp
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** From where the house is looked at, in radians above the table: from the side in a wide picture, from above in a tall one. */
private const val FROM_THE_SIDE = 0.64f
private const val FROM_ABOVE = 1.02f
private const val TALL = 0.6f
private const val WIDE = 1.5f

/** The rooms are trays of this depth, and the chosen one is lifted by this much. */
internal const val TRAY = 0.16f
internal const val LIFT = 0.26f

private val middleOfHouse = Offset(HOUSE_WIDTH / 2, HOUSE_DEPTH / 2)
private val widest = hypot(HOUSE_WIDTH, HOUSE_DEPTH)

/**
 * Places the house in a [picture] after it has been turned on the table by [turn] radians. It is
 * always drawn at the size that still fits when it is turned further.
 */
internal class PlanView(turn: Float, picture: Rect) {

    private val sine = sin(turn)
    private val cosine = cos(turn)
    private val tilt = lerp(
        FROM_ABOVE,
        FROM_THE_SIDE,
        ((picture.width / picture.height - TALL) / (WIDE - TALL)).coerceIn(0f, 1f)
    )
    private val depth = sin(tilt)
    private val upright = cos(tilt)
    private val above = (WALL_HEIGHT + LIFT) * upright
    private val below = TRAY * upright
    private val middle: Offset

    /** How many pixels a step measures. */
    val scale: Float =
        min(picture.width / widest, picture.height / (widest * depth + above + below))

    init {
        middle = picture.center + Offset(0f, (above - below) / 2 * scale)
    }

    fun project(point: Offset, height: Float = 0f): Offset {
        val (x, y) = point - middleOfHouse
        return middle + Offset(
            x * cosine - y * sine,
            (x * sine + y * cosine) * depth - height * upright
        ) * scale
    }

    fun roomAt(place: Offset): Room? {
        val across = (place.x - middle.x) / scale
        val back = (place.y - middle.y) / (scale * depth)
        val point =
            middleOfHouse + Offset(across * cosine + back * sine, back * cosine - across * sine)
        return Room.entries.find { it.floor.contains(point) }
    }

    /** Larger for whatever is nearer to the viewer. */
    fun nearness(point: Offset): Float = point.x * sine + point.y * cosine

    /** True for a side of the house that can be seen from outside; its opposite can be seen from inside. */
    fun isTowardsViewer(outwards: Offset): Boolean = nearness(outwards) > 0f

    /** The picture area that a room takes up, for touching it. */
    fun bounds(room: Room): Rect {
        val corners = room.floor.corners().map { project(it) }
        return Rect(
            corners.minOf { it.x },
            corners.minOf { it.y },
            corners.maxOf { it.x },
            corners.maxOf { it.y })
    }
}

/** Clockwise from the back left. */
internal fun Rect.corners(): List<Offset> = listOf(topLeft, topRight, bottomRight, bottomLeft)

/** One side of a rectangle on the plan, and the direction that leads away from it. */
internal class Side(val from: Offset, val to: Offset, val outwards: Offset)

internal fun Rect.sides(): List<Side> = listOf(
    Side(topLeft, topRight, Offset(0f, -1f)),
    Side(topRight, bottomRight, Offset(1f, 0f)),
    Side(bottomRight, bottomLeft, Offset(0f, 1f)),
    Side(bottomLeft, topLeft, Offset(-1f, 0f)),
)
