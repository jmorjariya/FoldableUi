package com.example.foldableui.ui.paper

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Every figure the app folds. Coordinates are on the 0–[GRID] grid; later facets lie on top. */
object Figures {

    val Square = PaperFigure(squareFacets)

    val Crane = figure(
        front(-0.35f, 55, 62, 99, 24, 64, 73),
        front(0.3f, 45, 62, 17, 24, 36, 73),
        front(-0.45f, 17, 24, 1, 39, 21, 34),
        front(-0.78f, 48, 60, 73, 3, 64, 62),
        back(-0.45f, 48, 60, 73, 3, 46, 38),
        front(0.3f, 36, 64, 50, 66, 50, 93),
        front(-0.5f, 64, 64, 50, 93, 50, 66),
        front(0.72f, 36, 64, 29, 5, 52, 66),
        front(0.12f, 52, 66, 29, 5, 64, 64),
    )

    val Book = figure(
        front(0.05f, 50, 34, 50, 90, 29, 80, 29, 24),
        front(0.35f, 29, 24, 29, 80, 5, 84, 5, 30),
        front(-0.5f, 50, 34, 50, 90, 71, 80, 71, 24),
        front(-0.2f, 71, 24, 71, 80, 95, 84, 95, 30),
        back(0.1f, 50, 26, 50, 82, 30, 73, 30, 17),
        back(0.75f, 30, 17, 30, 73, 7, 77, 7, 22),
        back(-0.45f, 50, 26, 50, 82, 70, 73, 70, 17),
        back(0.3f, 70, 17, 70, 73, 93, 77, 93, 22),
    )

    val Pinwheel = PaperFigure(
        listOf(0.65f to 0.35f, 0.25f to -0.1f, -0.2f to 0.1f, 0.3f to 0.5f).flatMapIndexed { quarter, (blade, fold) ->
            listOf(front(blade, 50, 50, 50, 3, 84, 16), back(fold, 50, 50, 84, 16, 67, 50))
                .map { it.turned(quarter * 90f) }
        },
    )

    val Plane = figure(
        front(0.6f, 96, 8, 4, 42, 37, 57),
        front(-0.75f, 96, 8, 37, 57, 45, 90),
        back(-0.35f, 96, 8, 45, 90, 57, 66),
        front(0.1f, 96, 8, 52, 64, 74, 80),
    )

    val FortuneTeller = PaperFigure(
        listOf(0.7f to 0.25f, 0.1f to -0.35f, -0.3f to -0.7f, 0.35f to -0.1f).flatMapIndexed { quarter, (outer, inner) ->
            listOf(
                front(outer, 48, 48, 4, 26, 26, 4),
                back(inner, 48, 48, 4, 26, 22, 50),
                back(inner - 0.15f, 48, 48, 26, 4, 50, 22),
            ).map { it.turned(quarter * 90f) }
        },
    )

    val Koi = figure(
        back(0.45f, 66, 47, 98, 16, 85, 50),
        back(-0.1f, 66, 53, 85, 50, 96, 82),
        front(-0.3f, 34, 26, 55, 8, 63, 34),
        front(-0.7f, 32, 73, 44, 92, 56, 67),
        back(0.6f, 2, 52, 24, 29, 30, 50),
        back(0.1f, 2, 52, 30, 50, 24, 72),
        front(0.62f, 24, 29, 46, 25, 30, 50),
        front(0.22f, 46, 25, 74, 50, 30, 50),
        front(-0.25f, 24, 72, 30, 50, 46, 74),
        front(-0.6f, 30, 50, 74, 50, 46, 74),
    )

    val Sun = PaperFigure((0 until SUN_RAYS).flatMap(::sunRay))

    val Bowl = figure(
        front(-0.55f, 61, 36, 92, 1, 95, 4, 65, 38),
        front(-0.3f, 54, 34, 82, 0, 85, 2, 58, 36),
        front(-0.55f, 3, 44, 26, 35, 50, 33, 50, 44),
        front(-0.7f, 50, 33, 74, 35, 97, 44, 50, 44),
        back(0.75f, 12, 45, 27, 29, 47, 24, 48, 54),
        back(0.15f, 47, 24, 69, 28, 88, 45, 48, 54),
        front(0.62f, 3, 44, 27, 53, 34, 80, 17, 66),
        front(0.25f, 27, 53, 50, 55, 50, 84, 34, 80),
        front(-0.2f, 50, 55, 73, 53, 66, 80, 50, 84),
        front(-0.6f, 73, 53, 97, 44, 83, 66, 66, 80),
        front(0.1f, 37, 80, 50, 83, 50, 92, 39, 90),
        front(-0.5f, 50, 83, 63, 80, 61, 90, 50, 92),
    )

    val House = figure(
        back(0.25f, 16, 46, 50, 58, 50, 92, 16, 78),
        back(-0.35f, 50, 58, 86, 44, 86, 76, 50, 92),
        front(-0.7f, 62, 58, 75, 53, 75, 81, 62, 87),
        front(0.6f, 3, 44, 34, 10, 50, 60),
        front(0.05f, 34, 10, 72, 6, 50, 60),
        front(-0.45f, 72, 6, 97, 42, 50, 60),
    )

    val Boat = figure(
        back(0.6f, 50, 8, 50, 64, 22, 57),
        back(0.05f, 50, 8, 78, 57, 50, 64),
        front(0.65f, 2, 46, 50, 63, 25, 88),
        front(-0.5f, 98, 46, 75, 88, 50, 63),
        front(0.15f, 25, 88, 50, 63, 50, 91),
        front(-0.2f, 50, 91, 50, 63, 75, 88),
    )

    val Butterfly = PaperFigure(
        listOf(
            front(0.65f, 48, 48, 12, 8, 4, 34),
            front(0.2f, 48, 48, 12, 8, 40, 22),
            front(-0.1f, 48, 48, 4, 34, 16, 54),
            back(0.5f, 48, 50, 16, 58, 14, 80),
            back(0.1f, 48, 50, 14, 80, 36, 92),
        ).withMirror(shade = 0.55f) + listOf(
            front(-0.9f, 50, 30, 53, 50, 50, 84),
            front(-0.6f, 50, 30, 47, 50, 50, 84),
        ),
    )

    val Fox = PaperFigure(
        listOf(
            front(0.55f, 12, 4, 38, 32, 14, 48),
            front(-0.4f, 18, 16, 33, 32, 19, 42),
            front(0.3f, 14, 48, 38, 32, 50, 62),
            back(0.6f, 14, 48, 50, 62, 50, 95),
        ).withMirror(shade = 0.5f) + listOf(
            front(0.05f, 38, 32, 62, 32, 50, 62),
            front(-1f, 43, 84, 57, 84, 50, 95),
        ),
    )

    val Aubergine = figure(
        front(0.1f, 63, 23, 80, 42, 52, 52),
        front(0.7f, 63, 23, 52, 52, 40, 34),
        front(0.45f, 40, 34, 52, 52, 20, 62),
        front(-0.35f, 80, 42, 72, 72, 52, 52),
        front(-0.65f, 52, 52, 72, 72, 44, 92),
        front(-0.05f, 20, 62, 52, 52, 44, 92),
        front(-0.4f, 20, 62, 44, 92, 20, 86),
        back(0.35f, 63, 23, 45, 20, 40, 40, 58, 33),
        back(-0.35f, 63, 23, 58, 33, 66, 46, 82, 44),
        back(-0.7f, 63, 23, 82, 44, 86, 28),
        back(-0.1f, 63, 23, 72, 5, 80, 9, 74, 27),
    )

    val MapleLeaf = PaperFigure(mapleLobes.flatMap(::mapleLobe) + front(-0.6f, 48, 56, 52, 56, 55, 96, 52, 97))

    val Torii = figure(
        front(0.5f, 2, 14, 50, 20, 50, 30, 8, 26),
        front(-0.1f, 50, 20, 98, 14, 92, 26, 50, 30),
        front(0.2f, 12, 44, 50, 44, 50, 52, 12, 52),
        front(-0.3f, 50, 44, 88, 44, 88, 52, 50, 52),
        front(-0.5f, 46, 30, 54, 30, 54, 44, 46, 44),
        front(0.55f, 22, 28, 27, 28, 24, 96, 17, 96),
        front(-0.35f, 27, 28, 32, 28, 31, 96, 24, 96),
        front(0.25f, 68, 28, 73, 28, 76, 96, 69, 96),
        front(-0.65f, 73, 28, 78, 28, 83, 96, 76, 96),
    )

    val all: Map<String, PaperFigure> = mapOf(
        "crane" to Crane, "book" to Book, "pinwheel" to Pinwheel, "plane" to Plane,
        "fortune teller" to FortuneTeller, "koi" to Koi, "sun" to Sun, "bowl" to Bowl,
        "house" to House, "boat" to Boat, "butterfly" to Butterfly, "fox" to Fox,
        "aubergine" to Aubergine, "maple leaf" to MapleLeaf, "torii" to Torii,
    )
}

private const val SUN_RAYS = 8
private const val SUN_VALLEY = 27f

/** Long rays show the back of the paper, short ones the front, each lit from the upper left. */
private fun sunRay(index: Int): List<Facet> {
    val angle = index * 360f / SUN_RAYS
    val long = index % 2 == 0
    val light = 0.3f * cos((angle - 315f).toRadians())
    val tip = if (long) 2f else 14f
    val backness = if (long) 1f else 0f
    fun half(tone: Float, side: Float): Facet {
        val centre = Offset(GRID / 2, GRID / 2)
        val valley = Offset(GRID / 2, SUN_VALLEY).turned(side * 360f / SUN_RAYS / 2)
        return Facet(listOf(centre, valley, Offset(GRID / 2, tip), Offset(GRID / 2, tip)), tone, backness)
    }
    return listOf(half(0.3f + light, -1f), half(-0.45f + light, 1f)).map { it.turned(angle) }
}

private class Lobe(val angle: Float, val length: Float, val spread: Float, val tone: Float)

private val mapleLobes = listOf(
    Lobe(-90f, 47f, 26f, 0.35f),
    Lobe(-38f, 45f, 22f, 0.35f),
    Lobe(14f, 33f, 20f, -0.1f),
    Lobe(-142f, 45f, 22f, -0.1f),
    Lobe(166f, 33f, 20f, -0.1f),
)

private fun mapleLobe(lobe: Lobe): List<Facet> {
    val base = Offset(GRID / 2, 56f)
    fun at(degrees: Float, distance: Float) =
        base + Offset(cos(degrees.toRadians()), sin(degrees.toRadians())) * distance
    val tip = at(lobe.angle, lobe.length)
    return listOf(
        Facet(listOf(base, at(lobe.angle - lobe.spread, lobe.length / 2), tip, tip), lobe.tone + 0.3f, 0f),
        Facet(listOf(base, tip, at(lobe.angle + lobe.spread, lobe.length / 2)).padded(), lobe.tone - 0.35f, 0f),
    )
}

private fun figure(vararg facets: Facet) = PaperFigure(facets.toList())

private fun front(tone: Float, vararg xy: Int) = facet(tone, 0f, xy)

private fun back(tone: Float, vararg xy: Int) = facet(tone, 1f, xy)

private fun facet(tone: Float, backness: Float, xy: IntArray): Facet {
    val corners = xy.toList().chunked(2) { (x, y) -> Offset(x.toFloat(), y.toFloat()) }
    return Facet(corners.padded(), tone, backness)
}

private fun List<Offset>.padded() = if (size == 3) this + last() else this

private fun Float.toRadians() = this * PI.toFloat() / 180f

private fun Offset.turned(degrees: Float): Offset {
    val centre = Offset(GRID / 2, GRID / 2)
    val (dx, dy) = this - centre
    val c = cos(degrees.toRadians())
    val s = sin(degrees.toRadians())
    return centre + Offset(dx * c - dy * s, dx * s + dy * c)
}

private fun Facet.turned(degrees: Float) = Facet(corners.map { it.turned(degrees) }, tone, backness)

private fun List<Facet>.withMirror(shade: Float) = this + map { facet ->
    Facet(facet.corners.map { Offset(GRID - it.x, it.y) }, (facet.tone - shade).coerceAtLeast(-1f), facet.backness)
}
