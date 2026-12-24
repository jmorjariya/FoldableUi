package com.example.foldableui.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SmallRadius
import com.example.foldableui.ui.theme.SmallShape

private val TabInset = 4.dp

/** Tabs of equal width. One slip of paper slides behind whichever is open. */
@Composable
fun FoldTabs(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheet = Orime.sheet
    val position = animateFloatAsState(selected.toFloat(), Motion.settle(), label = "tab")
    Row(
        modifier
            .fillMaxWidth()
            .clip(ControlShape)
            .background(sheet.line)
            .padding(TabInset)
            .selectableGroup()
            .drawBehind {
                val slip = Size(size.width / options.size, size.height)
                drawRoundRect(
                    sheet.front,
                    Offset(slip.width * position.value, 0f),
                    slip,
                    CornerRadius(12.dp.toPx())
                )
            },
    ) {
        options.forEachIndexed { index, option ->
            val isOpen = index == selected
            val color by animateColorAsState(
                if (isOpen) sheet.onFront else sheet.onGround,
                Motion.settle(),
                label = "ink"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(SmallShape)
                    .selectable(isOpen, role = Role.Tab) { onSelect(index) }
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                FittingText(
                    option,
                    Orime.type.label,
                    color = color,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

/** A filter that stays on until tapped again. When on, its corner is folded down. */
@Composable
fun PaperChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val sheet = Orime.sheet
    val container by animateColorAsState(
        if (selected) sheet.front else sheet.raised,
        Motion.settle(),
        label = "chip"
    )
    val ink by animateColorAsState(
        if (selected) sheet.onFront else sheet.onGround,
        Motion.settle(),
        label = "ink"
    )
    val ear = animateDpAsState(if (selected) 13.dp else 0.dp, Motion.crisp(), label = "ear")
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(vertical = 5.dp)
            .chipPaper({ container }, ear, sheet.back)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        FittingText(text, Orime.type.label, color = ink, maxLines = 1)
    }
}

private fun Modifier.chipPaper(color: () -> Color, ear: State<Dp>, earColor: Color) =
    graphicsLayer {
        shape = DogEarShape(SmallRadius, ear.value.coerceAtLeast(0.dp))
        clip = true
    }.drawWithContent {
        drawRect(color())
        drawContent()
        if (ear.value > 1.dp) drawEar(ear.value.toPx(), earColor)
    }

/** A row of chips with the spacing they share everywhere. */
@Composable
fun ChipRow(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { index, option ->
            PaperChip(
                option,
                index == selected,
                { onSelect(index) })
        }
    }
}
