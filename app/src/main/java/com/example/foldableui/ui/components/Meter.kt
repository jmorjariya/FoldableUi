package com.example.foldableui.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.Orime

private const val TRACK_TINT = 0.78f

/** How much of a limit is used. The rest of the track is a lighter step of the same colour. */
@Composable
fun Meter(
    share: Float,
    label: String,
    modifier: Modifier = Modifier,
    color: Color = Orime.sheet.mark,
    thickness: Dp = 8.dp
) {
    val track = lerp(color, Orime.sheet.raised, TRACK_TINT)
    val filled by animateFloatAsState(share.coerceIn(0f, 1f), Motion.settle(), label = "meter")
    val entrance = LocalEntrance.current
    Canvas(
        modifier
            .fillMaxWidth()
            .height(thickness)
            .progressSemantics(share.coerceIn(0f, 1f))
            .semantics { contentDescription = label },
    ) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        val width = size.width * filled * Motion.Unfold.transform(entrance())
        if (width >= size.height) drawRoundRect(
            color,
            size = Size(width, size.height),
            cornerRadius = radius
        )
    }
}
