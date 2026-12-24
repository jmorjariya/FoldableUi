package com.example.foldableui.feature.wallet

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.foldableui.R
import com.example.foldableui.day.yen
import com.example.foldableui.ui.components.RollingText
import com.example.foldableui.ui.components.paperShadow
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.Creases
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.paper.PaperFigure
import com.example.foldableui.ui.paper.creased
import com.example.foldableui.ui.theme.CardShape
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SheetColors

/** How much of a card shows above the one in front of it: its name and what is on it. */
private val Peek = 60.dp
private val CardHeight = 176.dp
private val FigureSize = 96.dp

/** The cards one behind the other, like the pockets of a folded paper case. Tapping one brings it to the front. */
@Composable
internal fun CardStack(wallet: WalletState, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    Box(
        modifier
            .fillMaxWidth()
            .height((Peek * (Purse.entries.size - 1) + CardHeight) * scale)
            .selectableGroup()
    ) {
        Purse.entries.forEach { purse ->
            key(purse) {
                // A card further forward is drawn over the others, also while they change places.
                val slot by animateFloatAsState(
                    wallet.order.indexOf(purse).toFloat(),
                    Motion.glide(),
                    label = "slot"
                )
                PurseCard(
                    purse = purse,
                    held = wallet.held(purse),
                    isInFront = purse == wallet.front,
                    onChoose = {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        wallet.bringForward(purse)
                    },
                    modifier = Modifier
                        .zIndex(slot)
                        .offset { IntOffset(0, (Peek * scale * slot).roundToPx()) }
                        .height(CardHeight * scale),
                )
            }
        }
    }
}

/** The paper a card is folded from. All three come from the two sides of this screen's sheet. */
private class CardPaper(
    val paper: Color,
    val ink: Color,
    val creases: Creases,
    val figure: PaperFigure,
    val figurePaper: SheetColors,
    val icon: Int
)

@Composable
private fun Purse.paper(): CardPaper {
    val sheet = Orime.sheet
    return when (this) {
        Purse.Travel -> CardPaper(
            sheet.front,
            sheet.onFront,
            Creases.Slant,
            Figures.Koi,
            sheet.turnedOver(),
            R.drawable.ic_contactless
        )

        Purse.Transit -> CardPaper(
            sheet.back,
            sheet.onBack,
            Creases.Fan,
            Figures.Boat,
            sheet,
            R.drawable.ic_train
        )

        Purse.Cash -> CardPaper(
            sheet.raised,
            sheet.onGround,
            Creases.Quarters,
            Figures.Crane,
            sheet,
            R.drawable.ic_payments
        )
    }
}

@Composable
private fun PurseCard(
    purse: Purse,
    held: Int,
    isInFront: Boolean,
    onChoose: () -> Unit,
    modifier: Modifier
) {
    val look = purse.paper()
    CompositionLocalProvider(LocalContentColor provides look.ink) {
        Box(
            modifier
                .fillMaxWidth()
                .selectable(isInFront, role = Role.RadioButton, onClick = onChoose)
                .semantics { contentDescription = "${purse.label}, ${held.yen()}" }
                .paperShadow()
                .clip(CardShape)
                .creased(look.paper, look.creases)
                .padding(horizontal = 18.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(Peek * LocalDensity.current.fontScale)
                    .clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically
            ) {
                Text(purse.label, Modifier.weight(1f), style = Orime.type.heading)
                RollingText(held.yen(), Orime.type.title)
            }
            Row(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(end = FigureSize, bottom = 18.dp)
                    .clearAndSetSemantics {},
                Arrangement.spacedBy(8.dp),
                Alignment.CenterVertically,
            ) {
                Icon(painterResource(look.icon), contentDescription = null, Modifier.size(22.dp))
                Text(purse.detail, style = Orime.type.label)
            }
            FoldedPaper(
                look.figure,
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 12.dp)
                    .size(FigureSize),
                look.figurePaper
            )
        }
    }
}
