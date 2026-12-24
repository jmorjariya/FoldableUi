package com.example.foldableui.feature.rooms

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/** The house, measured in steps from its back left corner. The street runs along the front. */
internal const val HOUSE_WIDTH = 6f
internal const val HOUSE_DEPTH = 8f
internal const val WALL_HEIGHT = 1.45f

internal enum class Flooring { Mats, Boards, Tiles, Gravel }

/** A block of paper that stands on the floor. */
@Immutable
internal class Block(val foot: Rect, val height: Float)

/** Six rooms of a town house. [lamp] is where the paper lantern stands. */
enum class Room(
    val label: String,
    internal val floor: Rect,
    internal val flooring: Flooring,
    internal val lamp: Offset,
    internal val furniture: Block? = null,
) {
    Garden("Garden", Rect(0f, 0f, 3.5f, 2.4f), Flooring.Gravel, Offset(2.9f, 0.7f)),
    Bath(
        "Bath",
        Rect(3.5f, 0f, 6f, 2.2f),
        Flooring.Tiles,
        Offset(4f, 0.5f),
        Block(Rect(4.6f, 0.35f, 5.7f, 1.5f), 0.42f)
    ),
    Tatami(
        "Tatami room",
        Rect(0f, 2.4f, 3.5f, 5.4f),
        Flooring.Mats,
        Offset(0.55f, 2.95f),
        Block(Rect(1.25f, 3.4f, 2.5f, 4.4f), 0.26f)
    ),
    Kitchen(
        "Kitchen",
        Rect(3.5f, 2.2f, 6f, 5.8f),
        Flooring.Boards,
        Offset(4.1f, 2.75f),
        Block(Rect(5.3f, 2.5f, 5.9f, 5.2f), 0.55f)
    ),
    Front(
        "Front room",
        Rect(0f, 5.4f, 3.5f, 8f),
        Flooring.Mats,
        Offset(0.55f, 5.95f),
        Block(Rect(1.5f, 5.9f, 2.7f, 7.6f), 0.14f)
    ),
    Entry(
        "Entry",
        Rect(3.5f, 5.8f, 6f, 8f),
        Flooring.Boards,
        Offset(5.45f, 6.9f),
        Block(Rect(3.6f, 5.9f, 5.9f, 6.4f), 0.16f)
    ),
}
