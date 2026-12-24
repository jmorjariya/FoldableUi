package com.example.foldableui.feature.kitchen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.PaperStepper
import com.example.foldableui.ui.components.RollingText
import com.example.foldableui.ui.components.Tick
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.theme.Orime

/** What to put on the counter, in amounts that follow the servings. Tapping something crosses it off. */
@Composable
internal fun Ingredients(kitchen: KitchenState, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FittingText("Servings", Orime.type.title, Modifier
                .weight(1f)
                .semantics { heading() })
            PaperStepper(kitchen.servings, { kitchen.servings = it }, SERVINGS, "Servings")
        }
        kitchen.recipe.ingredients.forEachIndexed { index, ingredient ->
            IngredientRow(
                name = ingredient.nameFor(kitchen.servings),
                amount = ingredient.amountFor(kitchen.servings),
                isGathered = ingredient in kitchen.gathered,
                modifier = Modifier.unfoldIn(index + 2),
            ) { kitchen.gather(ingredient) }
        }
    }
}

@Composable
private fun IngredientRow(
    name: String,
    amount: String,
    isGathered: Boolean,
    modifier: Modifier,
    onGather: () -> Unit
) {
    val sheet = Orime.sheet
    val haptics = LocalHapticFeedback.current
    val crossed by animateFloatAsState(
        if (isGathered) 1f else 0f,
        Motion.glide(),
        label = "crossed"
    )
    val ink by animateColorAsState(
        if (isGathered) sheet.onGroundSoft else sheet.onGround,
        Motion.settle(),
        label = "ink"
    )
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(isGathered, role = Role.Checkbox) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onGather()
            }
            .semantics { contentDescription = "$name, $amount" }
            .heightIn(min = 50.dp),
        Arrangement.spacedBy(14.dp),
        Alignment.CenterVertically,
    ) {
        PaperCheck(isGathered)
        Box(Modifier.weight(1f)) {
            Text(
                name,
                Modifier.drawWithContent {
                    drawContent()
                    if (crossed > 0f) drawLine(
                        ink,
                        Offset(0f, center.y),
                        Offset(size.width * crossed, center.y),
                        1.5.dp.toPx()
                    )
                },
                color = ink,
                style = Orime.type.body,
            )
        }
        RollingText(amount, Orime.type.heading, color = ink)
    }
}

/** An empty square until its paper unfolds from the left edge, half by half, and gets a tick. */
@Composable
private fun PaperCheck(isChecked: Boolean) {
    val sheet = Orime.sheet
    val open by animateFloatAsState(if (isChecked) 1f else 0f, Motion.glide(), label = "check")
    Box(Modifier.size(26.dp), Alignment.Center) {
        Canvas(Modifier.size(26.dp)) {
            val line = 2.dp.toPx()
            val round = CornerRadius(7.dp.toPx())
            val inner = Size(size.width - line, size.height - line)
            drawRoundRect(
                sheet.onGroundSoft,
                Offset(line / 2, line / 2),
                inner,
                round,
                Stroke(line),
                alpha = 1f - open
            )
            drawRoundRect(
                sheet.front,
                size = Size(size.width * open, size.height),
                cornerRadius = round
            )
        }
        Tick(sheet.onFront, { (open * 2f - 1f).coerceAtLeast(0f) }, size = 18.dp)
    }
}
