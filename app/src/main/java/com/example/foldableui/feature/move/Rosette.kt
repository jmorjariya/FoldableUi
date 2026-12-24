package com.example.foldableui.feature.move

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.rememberTurning
import com.example.foldableui.ui.paper.PaperShadow
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SheetColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

private const val FULL_TURN = 2 * PI.toFloat()
private const val DEGREES_IN_TURN = 360f

/** As shares of the radius of the whole rosette. */
private const val RING_WIDTH = 0.17f
private const val RING_STEP = 0.2f
private const val HEART = 0.39f

/** A fold that points away from the viewer looks this much shorter than one that points to them. */
private const val VALLEY = 0.982f
private const val ICON_SHARE = 0.68f

/** How much a ring that is not in front blends into the sheet behind it. */
private const val RECEDING = 0.34f

/** One ring of pleats, counted from the outside. Smaller rings have fewer pleats, so all are about as wide. */
private class Ring(index: Int) {
    val outer = 1f - index * RING_STEP
    val inner = outer - RING_WIDTH
    val pleats = 72 - index * 14
}

private val rings = Measure.entries.map { Ring(it.ordinal) }

/**
 * The goals of the day as rings of pleated paper around the fox. A ring closes when its goal is
 * reached, and past it the paper turns over and starts another round.
 */
@Composable
internal fun Rosette(move: MoveState, modifier: Modifier = Modifier) {
    val summary =
        Measure.entries.joinToString { "${it.unit} ${(move.progress(it) * 100).roundToInt()} percent" }
    Box(modifier, Alignment.Center) {
        Box(Modifier.aspectRatio(1f), Alignment.Center) {
            val rings = Modifier
                .fillMaxSize()
                .choosingRings { move.chosen = it }
            PleatedRings(
                move,
                rings.clearAndSetSemantics { contentDescription = "Goals: $summary" })
            RosetteHeart(move, Modifier.fillMaxSize(HEART))
        }
    }
}

private fun Modifier.choosingRings(onChoose: (Measure) -> Unit) = pointerInput(Unit) {
    detectTapGestures { touch -> ringAt(touch, size.width / 2f)?.let(onChoose) }
}

private fun ringAt(touch: Offset, radius: Float): Measure? {
    val reach = (touch - Offset(radius, radius)).getDistance() / radius
    return Measure.entries.firstOrNull { reach in rings[it.ordinal].inner..rings[it.ordinal].outer }
}

@Composable
private fun PleatedRings(move: MoveState, modifier: Modifier) {
    val sheet = Orime.sheet
    val entrance = LocalEntrance.current
    val filled = Measure.entries.map {
        animateFloatAsState(
            move.progress(it),
            Motion.settle(),
            label = "filled"
        )
    }
    val nearness = Measure.entries.map {
        animateFloatAsState(
            if (it == move.chosen) 1f else 0f,
            Motion.settle(),
            label = "nearness"
        )
    }
    val icons = Measure.entries.map { painterResource(it.icon) }
    val isWalking = move.stage == WalkStage.Walking
    val glint = rememberTurning(isWalking)
    val glow by animateFloatAsState(if (isWalking) 1f else 0f, Motion.settle(), label = "glow")
    val path = remember { Path() }
    PaperShadow(Modifier.fillMaxSize(), height = 7.dp) {
        rings.forEach {
            drawCircle(
                sheet.shadow,
                size.width / 2 * (it.outer + it.inner) / 2,
                style = Stroke(size.width / 2 * RING_WIDTH)
            )
        }
    }
    Canvas(modifier) {
        val opening = Motion.Unfold.transform(entrance())
        translate(center.x, center.y) {
            rings.forEachIndexed { index, ring ->
                val light = RingLight(sheet, nearness[index].value, glint() / DEGREES_IN_TURN, glow)
                drawRing(path, ring, filled[index].value * opening, light)
                drawIcon(ring, icons[index], sheet.onFront.copy(alpha = opening))
            }
        }
    }
}

/** How the pleats of one ring are coloured. A glint runs around them while a walk is under way. */
private class RingLight(
    val sheet: SheetColors,
    val nearness: Float,
    val glint: Float,
    val glow: Float
) {

    fun empty(tone: Float): Color = lerp(sheet.ground, sheet.back, 0.17f + 0.07f * tone)

    fun paper(tone: Float, along: Float, round: Int): Color {
        val away = abs(along - glint).let { minOf(it, 1f - it) } * 9f
        val lit = tone + glow * 0.9f * exp(-away * away)
        val color = sheet.facet(lit.coerceIn(-1f, 1f), backness = if (round == 0) 0f else 1f)
        return lerp(color, sheet.ground, RECEDING * (1f - nearness))
    }
}

private fun DrawScope.drawRing(path: Path, ring: Ring, filled: Float, light: RingLight) {
    val turn = filled * ring.pleats
    repeat(ring.pleats) { pleat ->
        val along = pleat / ring.pleats.toFloat()
        val tone = toneOf(pleat, along)
        if (pleat + 1 > turn) drawPleat(path, ring, pleat, 1f, light.empty(tone))
        // A second round lies on top of the first, so only the upper one of the two is drawn.
        val round = if (turn - ring.pleats > pleat) 1 else 0
        val open = (turn - round * ring.pleats - pleat).coerceIn(0f, 1f)
        if (round == 1 && open < 1f) drawPleat(
            path,
            ring,
            pleat,
            1f,
            light.paper(tone, along, round = 0)
        )
        if (open > 0f) drawPleat(path, ring, pleat, open, light.paper(tone, along, round))
    }
    if (filled > 1f) drawEdge(path, ring, turn - ring.pleats, light.sheet.shadow)
}

/** Every second pleat faces the light. Around the ring they turn towards it and away again, which makes it shine. */
private fun toneOf(pleat: Int, along: Float): Float {
    val facing = 0.24f + 0.2f * cos((along - 0.12f) * FULL_TURN)
    return if (pleat % 2 == 0) facing else -facing
}

private fun DrawScope.drawPleat(path: Path, ring: Ring, pleat: Int, open: Float, color: Color) {
    val radius = size.width / 2
    fun corner(fold: Float, reach: Float) = Offset(
        sin(fold / ring.pleats * FULL_TURN),
        -cos(fold / ring.pleats * FULL_TURN)
    ) * (reach * radius)

    val isRising = pleat % 2 == 0
    val from = pleat.toFloat()
    // A hair wider than it is, so that nothing shows between two pleats.
    val to = from + open + 0.04f
    path.rewind()
    listOf(
        corner(from, ring.inner),
        corner(from, ring.outer * if (isRising) VALLEY else 1f),
        corner(to, ring.outer * if (isRising) 1f else VALLEY),
        corner(to, ring.inner),
    ).forEachIndexed { index, at ->
        if (index == 0) path.moveTo(at.x, at.y) else path.lineTo(
            at.x,
            at.y
        )
    }
    path.close()
    drawPath(path, color)
}

/** The end of the second round throws a little shadow on the first. */
private fun DrawScope.drawEdge(path: Path, ring: Ring, turn: Float, shade: Color) {
    val pleat = ceil(turn).toInt().coerceAtMost(ring.pleats - 1)
    drawPleat(path, ring, pleat, 0.7f, shade.copy(alpha = 0.28f))
}

/** Says what a ring counts, on its very first pleats. */
private fun DrawScope.drawIcon(ring: Ring, icon: Painter, color: Color) {
    val radius = size.width / 2
    val side = RING_WIDTH * ICON_SHARE * radius
    val middle = (ring.outer + ring.inner) / 2 * radius
    translate(side * 0.18f, -middle - side / 2) {
        with(icon) {
            draw(
                Size(side, side),
                alpha = color.alpha,
                colorFilter = ColorFilter.tint(color.copy(alpha = 1f))
            )
        }
    }
}
