package com.example.foldableui.feature.atlas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.round
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.FigureShadow
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SmallShape
import com.example.foldableui.ui.theme.colors
import kotlin.math.PI
import kotlin.math.sin

private val PieceSize = 60.dp
private val BoatSize = 38.dp

/** Figures stand a little behind their place, and the chosen one makes room for the boat. */
private val Behind = 5.dp
private val BehindBoat = 15.dp

/** Figures that are not chosen are this large, compared to the one that is. */
private const val AT_REST = 0.72f

/** How much of the entrance has passed when the figures begin to stand up on the map. */
private const val STANDS_UP = 0.55f

/** The boat rocks this many times on its way from one stop to the next. */
private const val WAVES = 3f
private const val ROCKING = 7f

/** A figure for every place on today's route, and the boat, all standing on the map wherever the camera has it. */
@Composable
internal fun Pieces(atlas: AtlasState) {
    val stops = remember(atlas) { atlas.route.stops.distinctBy { it.at } }
    Layout(
        content = {
            stops.forEachIndexed { index, stop ->
                Piece(
                    stop,
                    index,
                    isChosen = stop.at == atlas.stop.at
                ) { atlas.choose(atlas.route.stops.indexOfLast { it.at == stop.at }) }
            }
            Boat(atlas)
        },
        modifier = Modifier.fillMaxSize(),
    ) { pieces, constraints ->
        val placed = pieces.map { it.measure(Constraints()) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            fun Placeable.stand(at: Offset, z: Float) {
                val point = atlas.camera.project(at, atlas.port).round()
                place(point.x - width / 2, point.y - height, z)
            }
            stops.forEachIndexed { index, stop -> placed[index].stand(stop.at, z = stop.at.y) }
            placed.last().stand(atlas.route.pointAt(atlas.boat), z = Float.MAX_VALUE)
        }
    }
}

@Composable
private fun Piece(stop: Stop, index: Int, isChosen: Boolean, onChoose: () -> Unit) {
    val colors = stop.sheet.colors(Orime.sheet.isDark)
    val entrance = LocalEntrance.current
    val size by animateFloatAsState(
        if (isChosen) 1f else AT_REST,
        spring(dampingRatio = 0.5f, stiffness = 320f),
        label = "size"
    )
    val flag by animateFloatAsState(if (isChosen) 1f else 0f, Motion.settle(), label = "flag")
    fun standing() =
        ((entrance() - STANDS_UP - index * 0.04f) / (1f - STANDS_UP - 0.2f)).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .size(PieceSize)
            .selectable(
                isChosen,
                remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onChoose
            )
            .semantics { contentDescription = "${stop.place} on the map" },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    translationY = -lerp(Behind, BehindBoat, flag).toPx()
                    scaleX = size
                    scaleY = size * Motion.Unfold.transform(standing())
                    alpha = (standing() * 3f).coerceAtMost(1f)
                },
        ) {
            FigureShadow(stop.figure, Modifier.fillMaxSize(), height = 5.dp)
            FoldedPaper(stop.figure, Modifier.fillMaxSize(), colors)
        }
        Flag(stop.place) { flag }
    }
}

/** The name of the chosen place, on a slip of paper above its figure. */
@Composable
private fun Flag(name: String, shown: () -> Float) {
    val sheet = Orime.sheet
    Text(
        text = name,
        modifier = Modifier
            .wrapContentSize(unbounded = true)
            .offset(y = -PieceSize - BehindBoat - 2.dp)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                alpha = (shown() * 2f).coerceIn(0f, 1f)
                scaleX = 0.8f + 0.2f * shown()
                scaleY = shown().coerceAtLeast(0f)
            }
            .background(sheet.onGround, SmallShape)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .clearAndSetSemantics { },
        color = sheet.ground,
        style = Orime.type.small,
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun Boat(atlas: AtlasState) {
    val entrance = LocalEntrance.current
    Box(
        Modifier
            .size(BoatSize)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0.8f)
                rotationZ = ROCKING * sin(atlas.boat * WAVES * 2 * PI.toFloat())
                translationY = size.height * 0.4f
                alpha = ((entrance() - STANDS_UP) * 4f).coerceIn(0f, 1f)
            },
    ) {
        FigureShadow(Figures.Boat, Modifier.fillMaxSize(), height = 4.dp)
        FoldedPaper(Figures.Boat, Modifier.fillMaxSize(), Orime.sheet.turnedOver())
    }
}
