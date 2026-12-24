package com.example.foldableui.feature.kirigami

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

private const val STEPS = 12

/** Finished sheets to start from. Shapes that lie on a fold, at 0 or 1, open to twice their width. */
internal val patterns: List<Design> = listOf(
    Design(
        name = "First snow",
        layers = 12,
        cuts = listOf(
            rim(
                listOf(
                    Offset(1f, 0.76f),
                    Offset(0.78f, 0.84f),
                    Offset(0.6f, 0.78f),
                    Offset(0.3f, 0.96f),
                    Offset(0f, 1f)
                )
            ),
            leaf(at = 0f, from = 0.54f, to = 0.92f, width = 0.24f),
            diamond(at = 0f, from = 0.29f, to = 0.48f, width = 0.34f),
            leaf(at = 1f, from = 0.2f, to = 0.44f, width = 0.36f),
            diamond(at = 1f, from = 0.49f, to = 0.7f, width = 0.3f),
            leaf(at = 0.5f, from = 0.54f, to = 0.72f, width = 0.12f),
            star(inner = 0.05f, outer = 0.15f),
        ),
    ),
    Design(
        name = "Chrysanthemum",
        layers = 8,
        cuts = listOf(
            rim(petals(count = 2)),
            leaf(at = 0.25f, from = 0.4f, to = 0.86f, width = 0.13f),
            leaf(at = 0.75f, from = 0.4f, to = 0.86f, width = 0.13f),
            leaf(at = 0.5f, from = 0.26f, to = 0.6f, width = 0.1f),
            leaf(at = 0f, from = 0.26f, to = 0.6f, width = 0.1f),
            leaf(at = 1f, from = 0.26f, to = 0.6f, width = 0.1f),
            star(inner = 0.07f, outer = 0.14f),
        ),
    ),
    Design(
        name = "Ripples",
        layers = 6,
        cuts = listOf(
            rim(petals(count = 3)),
            band(from = 0.08f, to = 0.92f, radius = 0.8f, thickness = 0.07f),
            band(from = -0.4f, to = 0.38f, radius = 0.64f, thickness = 0.075f),
            band(from = 0.62f, to = 1.4f, radius = 0.64f, thickness = 0.075f),
            band(from = 0.14f, to = 0.86f, radius = 0.48f, thickness = 0.075f),
            band(from = -0.4f, to = 0.3f, radius = 0.33f, thickness = 0.07f),
            band(from = 0.7f, to = 1.4f, radius = 0.33f, thickness = 0.07f),
            star(inner = 0.12f, outer = 0.2f),
        ),
    ),
)

/** Trims the outer edge down to a line that is given from the right fold to the left one. */
private fun rim(edge: List<Offset>) =
    Cut(
        listOf(
            Offset(-0.2f, 1.4f),
            Offset(1.2f, 1.4f),
            Offset(1.2f, edge.first().y)
        ) + edge + Offset(-0.2f, edge.last().y)
    )

private fun petals(count: Int): List<Offset> = List(STEPS * count + 1) { step ->
    val share = 1f - step / (STEPS * count).toFloat()
    Offset(share, 0.88f + 0.12f * bulge((share * count) % 1f).pow(0.6f))
}

private fun diamond(at: Float, from: Float, to: Float, width: Float) =
    Cut(
        listOf(
            Offset(at, from),
            Offset(at + width, (from + to) / 2),
            Offset(at, to),
            Offset(at - width, (from + to) / 2)
        )
    )

private fun leaf(at: Float, from: Float, to: Float, width: Float): Cut {
    fun side(sign: Float) = List(STEPS) { step ->
        val along = step / STEPS.toFloat()
        val share = if (sign > 0f) along else 1f - along
        Offset(at + sign * width * bulge(share), from + (to - from) * share)
    }
    return Cut(side(1f) + side(-1f))
}

/** A stretch of a ring, pointed at both ends. */
private fun band(from: Float, to: Float, radius: Float, thickness: Float): Cut {
    fun side(sign: Float) = List(STEPS) { step ->
        val along = step / STEPS.toFloat()
        val share = if (sign > 0f) along else 1f - along
        Offset(from + (to - from) * share, radius + sign * thickness / 2 * bulge(share).pow(0.5f))
    }
    return Cut(side(1f) + side(-1f))
}

/** From 0 up to 1 and back to 0. Rounding can leave the sine just below zero, which has no root. */
private fun bulge(share: Float): Float = sin(PI.toFloat() * share).coerceAtLeast(0f)

/** Opens the tip, starting a little below it so that not even a speck is left. */
private fun star(inner: Float, outer: Float) =
    Cut(
        listOf(
            Offset(0.5f, -0.05f),
            Offset(-0.2f, outer),
            Offset(0f, outer),
            Offset(1f, inner),
            Offset(1.2f, inner)
        )
    )
