package com.example.foldableui.feature.move

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import com.example.foldableui.day.asClock
import com.example.foldableui.ui.components.RollingText
import com.example.foldableui.ui.motion.LeafPad
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.theme.Orime

private const val FOX_SHARE = 0.66f
private const val DIGIT_SHARE = 0.6f
private const val TIME_SHARE = 0.29f

/** What the middle of the rosette shows, in the order the leaves lie on top of one another. */
private sealed class Leaf(val order: Long) {
    data object Fox : Leaf(0)
    data class Count(val left: Int) : Leaf(10L - left)
    data object Time : Leaf(20)
}

/** The fox while resting. Then the countdown, leaf by leaf, and the time of the walk under the last one. */
@Composable
internal fun RosetteHeart(move: MoveState, modifier: Modifier = Modifier) {
    val leaf = when (move.stage) {
        WalkStage.Resting -> Leaf.Fox
        WalkStage.CountingDown -> Leaf.Count(move.countdown)
        WalkStage.Walking, WalkStage.Paused -> Leaf.Time
    }
    BoxWithConstraints(modifier) {
        val width = maxWidth
        LeafPad(leaf, { it.order }, Orime.sheet.shadow, Modifier.fillMaxSize()) { shown ->
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Orime.sheet.raised, CircleShape),
                Alignment.Center
            ) {
                when (shown) {
                    Leaf.Fox -> Fox()
                    is Leaf.Count -> RollingText(
                        shown.left.toString(),
                        figures(width * DIGIT_SHARE),
                        color = Orime.sheet.onGround
                    )

                    Leaf.Time -> RollingText(
                        move.walked.toInt().asClock(),
                        figures(width * TIME_SHARE),
                        color = Orime.sheet.onGround,
                        isClock = true
                    )
                }
            }
        }
    }
}

@Composable
private fun Fox() {
    val entrance = LocalEntrance.current
    FoldedPaper(Figures.Fox, Modifier.fillMaxSize(FOX_SHARE), Orime.sheet, progress = entrance)
}

/** Figures that fill the rosette the same way at every size, however large the letters around it are. */
@Composable
private fun figures(height: Dp): TextStyle {
    val size = with(LocalDensity.current) { height.toSp() }
    return Orime.type.display.copy(fontSize = size, lineHeight = 1.1.em)
}
