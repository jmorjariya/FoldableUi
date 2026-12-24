package com.example.foldableui.feature.kirigami

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.PaperShadow
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SheetColors
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val FALL_MILLIS = 640
private const val SPIN = 38f
private const val TUMBLES = 1.5f
private val FallDistance = 190.dp

/** Points of a stroke that are closer together than this say nothing new. */
private val StrokeStep = 3.dp

/** Room for the shadow and for the layers that peep out below the top one. */
private val TableMargin = 14.dp
private val LayerStep = 1.6.dp
private const val LAYERS_SHOWN = 3
private val ScissorsSize = 26.dp

/** Which way the scissors of the icon point, in degrees from upright. */
private const val ICON_TURN = 90f

/** Where a screen reader punches its holes, one after the other: along the middle of the packet first, and then beside it. */
private val holes = listOf(0.5f, 0.25f, 0.75f).flatMap { across ->
    listOf(
        0.6f,
        0.4f,
        0.8f,
        0.5f,
        0.7f
    ).map { Offset(across, it) }
}

/** Part of a layer: whatever paper there is inside the [outline]. */
private class Piece(val paper: PaperPicture, val outline: Path)

/** The folded paper as it lies on the table with its tip at [tip]. Finds the cuts that take some of it away. */
private class Packet(
    private val wedge: Wedge,
    private val cuts: List<Cut>,
    private val tip: Offset,
    private val radius: Float
) {

    fun cutAt(points: List<Offset>, isTap: Boolean): Cut? {
        val places = points.map { wedge.pointAt((it - tip) / radius) }
        val cut = if (isTap) punch(places.first(), wedge) else cutAlong(places, wedge)
        return cut?.takeIf { it.removesPaper(cuts, wedge) }
    }

    fun nextHole(): Cut? =
        holes.map { punch(it, wedge) }.firstOrNull { it.removesPaper(cuts, wedge) }
}

/** The piece that has just been cut out, on its way down. */
@Stable
private class Scrap {
    var piece by mutableStateOf<Piece?>(null)
        private set
    val fall = Animatable(0f)

    suspend fun drop(piece: Piece) {
        fall.snapTo(0f)
        this.piece = piece
        fall.animateTo(1f, tween(FALL_MILLIS, easing = FastOutLinearInEasing))
        this.piece = null
    }
}

/** The folded packet with its tip at the bottom. Dragging around a piece cuts it out, a straight line leaves a slit, and a tap punches a hole. */
@Composable
internal fun CuttingTable(kirigami: KirigamiState, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val sheet = Orime.sheet
    val scissors = painterResource(R.drawable.ic_content_cut)
    val angle by animateFloatAsState(
        wedgeOf(kirigami.design.layers).angle,
        Motion.settle(),
        label = "angle"
    )
    val wedge = Wedge(angle)
    val scrap = remember { Scrap() }
    var stroke by remember { mutableStateOf(emptyList<Offset>()) }
    BoxWithConstraints(modifier) {
        val margin = with(density) { TableMargin.toPx() }
        val tip = Offset(constraints.maxWidth / 2f, constraints.maxHeight - margin)
        val radius = min(
            tip.y - margin / 2,
            (constraints.maxWidth / 2f - margin) / sin(wedge.angle / 2)
        ).coerceAtLeast(1f)
        val cuts = kirigami.design.cuts
        val paper = remember(cuts, wedge, radius) { PaperPicture(wedge, cuts, radius) }
        val packet = remember(paper, tip) { Packet(wedge, cuts, tip, radius) }
        val take = { cut: Cut ->
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            kirigami.cut(cut)
            scope.launch { scrap.drop(Piece(paper, outlineOf(cut, wedge, radius))) }
            Unit
        }
        PaperShadow(Modifier.fillMaxSize(), height = 9.dp) {
            translate(tip.x, tip.y) {
                drawPaper(
                    paper,
                    sheet.shadow
                )
            }
        }
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            translate(tip.x, tip.y) { drawPacket(paper, radius, sheet) }
        }
        Canvas(
            Modifier
                .fillMaxSize()
                .cutting(
                    onStroke = { stroke = it },
                    onFinish = { points, isTap -> packet.cutAt(points, isTap)?.let(take) })
                .semantics {
                    contentDescription = "Folded paper"
                    onClick("Punch a hole") {
                        val hole = packet.nextHole()
                        hole?.let(take)
                        hole != null
                    }
                },
        ) {
            translate(tip.x, tip.y) { scrap.piece?.let { drawScrap(it, scrap.fall.value, sheet) } }
            if (stroke.size > 1) drawStroke(stroke, scissors, sheet)
        }
    }
}

@Composable
private fun Modifier.cutting(
    onStroke: (List<Offset>) -> Unit,
    onFinish: (List<Offset>, isTap: Boolean) -> Unit
): Modifier {
    val latestStroke by rememberUpdatedState(onStroke)
    val latestFinish by rememberUpdatedState(onFinish)
    return pointerInput(Unit) {
        detectStrokes(
            { latestStroke(it) },
            { points, isTap -> latestFinish(points, isTap) })
    }
}

private suspend fun PointerInputScope.detectStrokes(
    onStroke: (List<Offset>) -> Unit,
    onFinish: (List<Offset>, isTap: Boolean) -> Unit
) {
    val step = StrokeStep.toPx()
    awaitEachGesture {
        val down = awaitFirstDown()
        var points = listOf(down.position)
        val isComplete = drag(down.id) { change ->
            change.consume()
            if ((change.position - points.last()).getDistance() < step) return@drag
            points = points + change.position
            onStroke(points)
        }
        onStroke(emptyList())
        val isTap = points.all { (it - down.position).getDistance() < viewConfiguration.touchSlop }
        if (isComplete) onFinish(points, isTap)
    }
}

/**
 * The top layer, and the edges of a few more under it, which show the front and the back of the
 * paper in turn. Needs a surface to itself, because the light only falls where there is paper.
 */
private fun DrawScope.drawPacket(paper: PaperPicture, radius: Float, sheet: SheetColors) {
    (LAYERS_SHOWN downTo 0).forEach { layer ->
        val step = LayerStep.toPx() * layer
        translate(step, step * 0.7f) {
            drawPaper(
                paper,
                sheet.facet(-0.12f * layer, backness = (layer % 2).toFloat())
            )
        }
    }
    val across = radius * 0.4f
    val light = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.16f),
            Color.Transparent,
            sheet.shadow.copy(alpha = 0.2f)
        ),
        start = Offset(-across, -radius),
        end = Offset(across, 0f),
    )
    drawRect(light, Offset(-size.width / 2, -size.height), size, blendMode = BlendMode.SrcAtop)
}

/** Turns over again and again on its way down, so that it shows the back of the paper too. */
private fun DrawScope.drawScrap(piece: Piece, fall: Float, sheet: SheetColors) {
    val middle = piece.outline.getBounds().center
    val depth = FallDistance.toPx() * fall
    val width = cos(2 * PI.toFloat() * TUMBLES * fall)
    withTransform({
        translate(top = depth)
        rotate(SPIN * fall, middle)
        scale(width, 1f, middle)
        clipPath(piece.outline)
    }) {
        drawPaper(
            piece.paper,
            sheet.facet(0.1f, backness = if (width < 0f) 1f else 0f),
            alpha = 1f - fall * fall
        )
    }
}

/** The line cut so far, how it would close if the finger left now, and the scissors at its end. */
private fun DrawScope.drawStroke(points: List<Offset>, scissors: Painter, sheet: SheetColors) {
    val path = Path().apply {
        points.forEachIndexed { index, point ->
            if (index == 0) moveTo(
                point.x,
                point.y
            ) else lineTo(point.x, point.y)
        }
    }
    drawPath(path, sheet.ground, alpha = 0.5f)
    val width = 2.5.dp.toPx()
    drawPath(
        path,
        sheet.onGround,
        style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    val dashes = PathEffect.dashPathEffect(floatArrayOf(width * 2, width * 2.4f))
    drawLine(
        sheet.onGround,
        points.last(),
        points.first(),
        width * 0.7f,
        StrokeCap.Round,
        dashes,
        alpha = 0.6f
    )
    val along = points.last() - points[(points.lastIndex - 3).coerceAtLeast(0)]
    val side = ScissorsSize.toPx()
    rotate(atan2(along.y, along.x) * 180f / PI.toFloat() + ICON_TURN, points.last()) {
        translate(points.last().x - side / 2, points.last().y - side * 0.2f) {
            with(scissors) {
                draw(
                    Size(side, side),
                    colorFilter = ColorFilter.tint(sheet.onGround)
                )
            }
        }
    }
}
