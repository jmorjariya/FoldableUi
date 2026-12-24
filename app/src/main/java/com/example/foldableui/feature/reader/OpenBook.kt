package com.example.foldableui.feature.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.DpRect
import com.example.foldableui.ui.theme.Orime
import kotlin.math.PI
import kotlin.math.sign
import kotlin.math.sin

private const val FLAT = 180f
private const val EDGE_ON = 90f
private const val CAMERA = 30f
private const val LEAF_SHADE = 0.3f
private const val CAST_SHADE = 0.22f

/**
 * The pages lying open, and above them the leaf being turned around the spine. The leaf carries the
 * page that is leaving on its front and the one that is arriving on its back, as paper does.
 */
@Composable
internal fun OpenBook(
    book: TypesetBook,
    opening: Opening,
    turn: PageTurn,
    frame: BookFrame,
    page: @Composable (page: BookPage?, isSecond: Boolean) -> Unit,
) {
    val direction by remember(turn) { derivedStateOf { turn.turned.sign.toInt() } }
    val earlier = book.pages(if (direction < 0) book.turned(opening, -1) ?: opening else opening)
    val later = book.pages(if (direction > 0) book.turned(opening, 1) ?: opening else opening)
    // 0 while the earlier opening lies there, 1 once the later one does.
    val passed = { if (turn.turned < 0f) 1f + turn.turned else turn.turned }

    if (frame.second == null) {
        Lying(frame.first, shade = { if (direction == 0) 0f else 1f - passed() }) {
            page(
                later[0],
                false
            )
        }
        if (direction != 0) Leaf(
            frame.first,
            frame.isUpright,
            isSecond = true,
            { EDGE_ON * passed() }) { page(earlier[0], false) }
        return
    }
    Lying(frame.first, shade = { if (direction == 0) 0f else passed() }) { page(earlier[0], false) }
    Lying(frame.second, shade = { if (direction == 0) 0f else 1f - passed() }) {
        page(
            later[1],
            true
        )
    }
    if (direction != 0) {
        Leaf(frame.second, frame.isUpright, isSecond = true, { FLAT * passed() }) {
            page(
                earlier[1],
                true
            )
        }
        Leaf(frame.first, frame.isUpright, isSecond = false, { FLAT * passed() - FLAT }) {
            page(
                later[0],
                false
            )
        }
    }
}

/** A page flat on the table, in the [shade] of the leaf above it. */
@Composable
private fun Lying(rect: DpRect, shade: () -> Float, content: @Composable () -> Unit) {
    val shadow = Orime.sheet.shadow
    val layer = Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    Box(Modifier
        .at(rect)
        .then(layer)
        .shaded(shadow) { CAST_SHADE * shade() }) { content() }
}

/** One side of the leaf in the air, [angle] degrees from lying flat. It hinges on its edge at the spine. */
@Composable
private fun Leaf(
    rect: DpRect,
    isUpright: Boolean,
    isSecond: Boolean,
    angle: () -> Float,
    content: @Composable () -> Unit,
) {
    val shadow = Orime.sheet.shadow
    val spine = if (isSecond) 0f else 1f
    Box(
        Modifier
            .at(rect)
            .clearAndSetSemantics {}
            .graphicsLayer {
                val turned = angle()
                alpha = if (turned > -EDGE_ON && turned < EDGE_ON) 1f else 0f
                cameraDistance = CAMERA
                compositingStrategy = CompositingStrategy.Offscreen
                transformOrigin =
                    if (isUpright) TransformOrigin(spine, 0.5f) else TransformOrigin(0.5f, spine)
                if (isUpright) rotationY = -turned else rotationX = turned
            }
            .shaded(shadow) { LEAF_SHADE * sin(angle() * PI.toFloat() / FLAT).let { if (it < 0f) -it else it } },
    ) { content() }
}

/** Darkens the paper but nothing around it, so rounded and folded corners stay clean. Needs a layer of its own. */
private fun Modifier.shaded(color: Color, amount: () -> Float): Modifier = drawWithContent {
    drawContent()
    val alpha = amount()
    if (alpha > 0f) drawRect(color, alpha = alpha.coerceAtMost(1f), blendMode = BlendMode.SrcAtop)
}
