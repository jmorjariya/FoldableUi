package com.example.foldableui.feature.kirigami

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.PaperShadow
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SheetColors
import kotlin.math.abs
import kotlin.math.cos

private const val FOLD_UP_MILLIS = 380
private const val OPEN_MILLIS = 1_050

/** Layers narrower than this stand on their edge, and there is nothing to see of them. */
private const val EDGE_ON = 0.02f

/** The light comes from the upper left, in radians from upright. */
private const val LIGHT = -0.8f
private const val SUNLIGHT = 0.2f
private const val SLOPE = 0.14f
private const val LEANING_SHADE = 0.3f

/** How much paler a layer is that shows its other side. */
private const val LINING = 0.14f

/** What the sheet shows while it keeps up with the design: one cut grows open, and for anything more the paper folds up first. */
@Stable
private class SheetMotion(design: Design) {
    var shown by mutableStateOf(design)
        private set

    /** The cut that is just opening, or closing again after an undo. */
    var moving by mutableStateOf<Cut?>(null)
        private set
    val growth = Animatable(1f)
    val spread = Animatable(1f)

    /** The cuts that stay as they are for now. */
    val settled: List<Cut> get() = moving?.let { shown.cuts - it } ?: shown.cuts

    suspend fun follow(design: Design) {
        val before = shown
        when {
            design.isAnotherSheetThan(before) -> {
                moving = null
                spread.animateTo(0f, tween(FOLD_UP_MILLIS, easing = FastOutSlowInEasing))
                shown = design
            }

            design.cuts.size > before.cuts.size -> grow(
                design.cuts.last(),
                design,
                from = 0f,
                to = 1f
            )

            design.cuts.size < before.cuts.size -> grow(
                before.cuts.last(),
                design,
                from = 1f,
                to = 0f
            )

            else -> {
                moving = null
                shown = design
            }
        }
        spread.animateTo(1f, tween(OPEN_MILLIS, easing = Motion.Unfold))
    }

    /** A cut that is still moving goes on from where it is. */
    private suspend fun grow(cut: Cut, design: Design, from: Float, to: Float) {
        if (moving != cut) growth.snapTo(from)
        moving = cut
        shown = design
        growth.animateTo(to, Motion.settle())
        moving = null
    }
}

/** The whole sheet, as far open as it has been pulled. */
@Composable
internal fun OpenedSheet(kirigami: KirigamiState, modifier: Modifier = Modifier) {
    val motion = remember(kirigami) { SheetMotion(kirigami.design) }
    LaunchedEffect(kirigami.design) { motion.follow(kirigami.design) }
    val angle by animateFloatAsState(
        wedgeOf(motion.shown.layers).angle,
        Motion.settle(),
        label = "angle"
    )
    val wedge = Wedge(angle)
    val entrance = LocalEntrance.current
    val sheet = Orime.sheet
    BoxWithConstraints(
        modifier.semantics {
            contentDescription = "Opened sheet"
            stateDescription = kirigami.design.summary
        },
    ) {
        val radius = minOf(constraints.maxWidth, constraints.maxHeight) / 2f
        val settled = motion.settled
        val paper = remember(settled, wedge, radius) { PaperPicture(wedge, settled, radius) }
        fun DrawScope.sheet(colorOf: Fan.(Int) -> Color) {
            val hole = motion.moving?.let {
                outlineOf(
                    it,
                    wedge,
                    radius,
                    motion.growth.value.coerceAtLeast(0f)
                )
            }
            val open = kirigami.open * motion.spread.value * Motion.Unfold.transform(entrance())
            drawFan(Fan(wedge, motion.shown.layers, open), paper, hole, radius, colorOf)
        }
        PaperShadow(Modifier.fillMaxSize(), height = 10.dp) { sheet { sheet.shadow } }
        Canvas(Modifier.fillMaxSize()) { sheet { layer -> lit(layer, sheet) } }
    }
}

private fun DrawScope.drawFan(
    fan: Fan,
    paper: PaperPicture,
    hole: Path?,
    radius: Float,
    colorOf: Fan.(Int) -> Color
) {
    translate(center.x, center.y + radius * (1f - fan.depth) / 2) {
        repeat(fan.layers) { layer ->
            if (abs(fan.width(layer)) < EDGE_ON) return@repeat
            withTransform({
                transform(fan.matrix(layer))
                if (hole != null) clipPath(hole, ClipOp.Difference)
            }) { drawPaper(paper, fan.colorOf(layer)) }
        }
    }
}

/** Neighbouring layers never lie quite flat, so they catch the light differently. The ones folding over lose most of it. */
private fun Fan.lit(layer: Int, sheet: SheetColors): Color {
    val slope = if (layer % 2 == 0) SLOPE else -SLOPE
    val lean = 1f - abs(width(layer))
    val tone = slope + SUNLIGHT * cos(direction(layer) - LIGHT) - lean * LEANING_SHADE
    return sheet.facet(tone.coerceIn(-1f, 1f), backness = if (width(layer) < 0f) LINING else 0f)
}
