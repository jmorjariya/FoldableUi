package com.example.foldableui.feature.kitchen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.ui.components.ButtonTone
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.PaperButton
import com.example.foldableui.ui.components.RoomFor
import com.example.foldableui.ui.motion.Replacing
import com.example.foldableui.ui.theme.Orime

private const val SERVED =
    "Eat it while the glaze still bubbles. What is left over is good cold tomorrow."

/** What to do now and what it takes. Every step has the room that the longest one needs. */
@Composable
internal fun StepWords(
    kitchen: KitchenState,
    modifier: Modifier = Modifier,
    title: TextStyle = Orime.type.title,
    text: TextStyle = Orime.type.body
) {
    val steps = kitchen.recipe.steps
    val isServed = kitchen.isServed
    val evenly = text.copy(lineBreak = LineBreak.Heading)
    Column(modifier, Arrangement.spacedBy(5.dp)) {
        Replacing(if (isServed) "Dinner is ready" else kitchen.step.title) {
            FittingText(
                it,
                title,
                Modifier.semantics { heading() })
        }
        RoomFor(steps.map { it.text } + SERVED, evenly, Modifier.fillMaxWidth()) {
            Replacing(if (isServed) SERVED else kitchen.step.text) { Text(it, style = evenly) }
        }
        RoomFor(steps.indices.map(kitchen::needed), Orime.type.label, Modifier.fillMaxWidth()) {
            Replacing(if (isServed) "" else kitchen.needed(kitchen.index)) {
                Text(it, color = Orime.sheet.onGroundSoft, style = Orime.type.label)
            }
        }
    }
}

/** Two by two, big enough for floury fingers. None of them moves or changes size from step to step. */
@Composable
internal fun StepControls(kitchen: KitchenState, modifier: Modifier = Modifier) {
    val isServed = kitchen.isServed
    val isTimeUp = kitchen.isTimeUp && !isServed
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PaperButton(
                "+1 min",
                kitchen::addMinute,
                Modifier.weight(SMALL),
                tone = ButtonTone.Quiet,
                enabled = !isServed
            )
            PaperButton(
                text = if (kitchen.isRunning) "Pause timer" else "Start timer",
                onClick = kitchen::startOrPause,
                modifier = Modifier.weight(1f - SMALL),
                icon = if (kitchen.isRunning) R.drawable.ic_pause_fill else R.drawable.ic_play_arrow_fill,
                tone = if (isTimeUp || isServed) ButtonTone.Quiet else ButtonTone.Front,
                enabled = !isTimeUp && !isServed,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PaperButton(
                "Back",
                kitchen::back,
                Modifier.weight(SMALL),
                tone = ButtonTone.Quiet,
                enabled = kitchen.index > 0 || isServed
            )
            PaperButton(
                text = when {
                    isServed -> "Cook it again"
                    kitchen.index == kitchen.recipe.steps.lastIndex -> "Serve"
                    else -> "Next step"
                },
                onClick = kitchen::next,
                modifier = Modifier.weight(1f - SMALL),
                tone = if (isTimeUp) ButtonTone.Front else ButtonTone.Back,
            )
        }
    }
}

/** The share of a row that its smaller button takes. */
private const val SMALL = 0.36f

/** Everything about the current step in one column, for pages that show its time somewhere else. */
@Composable
internal fun CookingStep(kitchen: KitchenState, modifier: Modifier = Modifier) {
    Column(modifier, Arrangement.spacedBy(10.dp)) {
        StepMarks(kitchen)
        StepWords(kitchen)
        StepControls(kitchen)
    }
}
