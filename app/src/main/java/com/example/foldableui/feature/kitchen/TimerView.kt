package com.example.foldableui.feature.kitchen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.foldableui.day.asTimer
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.RollingText
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.Replacing
import com.example.foldableui.ui.motion.foldAway
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.theme.Orime
import kotlin.math.ceil

/** The fan with its time below. When dinner is served a bowl unfolds where the fan was. */
@Composable
internal fun TimerView(kitchen: KitchenState, modifier: Modifier = Modifier) {
    val isServed = kitchen.isServed
    val served by animateFloatAsState(if (isServed) 1f else 0f, Motion.glide(), label = "served")
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier
            .weight(1f)
            .fillMaxWidth(), Alignment.Center) {
            PaperFan(
                kitchen.share,
                kitchen.isTimeUp,
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 1f - served })
            FoldedPaper(
                Figures.Bowl,
                Modifier
                    .fillMaxSize()
                    .padding(8.dp)
                    .graphicsLayer { alpha = served },
                Orime.sheet.turnedOver(),
                progress = { served },
            )
        }
        Box(Modifier.padding(top = 6.dp), Alignment.Center) {
            val seconds = ceil(kitchen.remaining).toInt()
            RollingText(
                seconds.asTimer(),
                Orime.type.hero,
                Modifier
                    .foldAway { served }
                    .spokenIf(!isServed),
                isClock = true
            )
            FittingText(
                "Itadakimasu",
                Orime.type.display,
                Modifier
                    .foldAway { 1f - served }
                    .spokenIf(isServed)
            )
        }
        Replacing(
            kitchen.caption,
            Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            FittingText(
                it,
                Orime.type.label,
                maxLines = 1
            )
        }
    }
}

private fun Modifier.spokenIf(isShown: Boolean): Modifier =
    if (isShown) this else clearAndSetSemantics {}

private val KitchenState.caption: String
    get() = when {
        isServed -> "Enjoy your meal"
        isTimeUp -> "Time is up"
        isRunning -> "left for this step"
        share < 1f -> "paused"
        else -> "for this step"
    }
