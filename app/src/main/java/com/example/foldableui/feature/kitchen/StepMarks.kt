package com.example.foldableui.feature.kitchen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.Orime
import kotlin.math.PI
import kotlin.math.cos

private val MarkArea = 48.dp
private val MarkSize = 34.dp

/** The marks are smaller than what can be touched, and line up with the text by their paper. */
private val MarkInset = (MarkArea - MarkSize) / 2

/** One square of paper for each step. It is folded in half when the step is done, and tapping it goes there. */
@Composable
internal fun StepMarks(kitchen: KitchenState, modifier: Modifier = Modifier) {
    Row(modifier
        .offset(x = -MarkInset)
        .selectableGroup()) {
        kitchen.recipe.steps.forEachIndexed { index, step ->
            val isCurrent = index == kitchen.index && !kitchen.isServed
            StepMark(index, step.title, isCurrent, kitchen.isDone(index)) { kitchen.goTo(index) }
        }
    }
}

@Composable
private fun StepMark(
    index: Int,
    title: String,
    isCurrent: Boolean,
    isDone: Boolean,
    onChoose: () -> Unit
) {
    val sheet = Orime.sheet
    val folded by animateFloatAsState(if (isDone) 1f else 0f, Motion.settle(), label = "folded")
    val paper by animateColorAsState(
        if (isCurrent) sheet.front else sheet.line,
        Motion.settle(),
        label = "mark"
    )
    val ink = if (isCurrent) sheet.onFront else sheet.onGround
    val path = remember { Path() }
    Box(
        Modifier
            .size(MarkArea)
            .selectable(isCurrent, onClick = onChoose)
            .semantics {
                contentDescription = "Step ${index + 1}, $title"
                stateDescription = if (isDone) "Done" else if (isCurrent) "Now" else "Still to come"
            },
        Alignment.Center,
    ) {
        Canvas(Modifier.size(MarkSize)) {
            drawHalfFolded(
                path,
                folded.coerceIn(0f, 1f),
                paper,
                sheet.back,
                sheet.mark
            )
        }
        Text(
            "${index + 1}",
            Modifier.drawWithContent { if (folded < 0.5f) drawContent() },
            ink,
            style = Orime.type.label
        )
    }
}

/** A square whose lower left corner is brought over to the upper right one, showing the back of the paper. */
private fun DrawScope.drawHalfFolded(
    path: Path,
    folded: Float,
    front: Color,
    back: Color,
    edge: Color
) {
    val corner = Offset(size.width, 0f)
    val opposite = Offset(0f, size.height)
    val tip = center + (opposite - center) * cos(PI.toFloat() * folded)
    listOf(corner to front, tip to if (folded < 0.5f) front else back).forEach { (point, color) ->
        path.rewind()
        path.moveTo(0f, 0f)
        path.lineTo(size.width, size.height)
        path.lineTo(point.x, point.y)
        path.close()
        drawPath(path, if (point == tip) lerp(color, Color.Black, 0.12f * (1f - folded)) else color)
    }
    drawPath(path, edge, alpha = folded, style = Stroke(1.5.dp.toPx(), join = StrokeJoin.Round))
}
