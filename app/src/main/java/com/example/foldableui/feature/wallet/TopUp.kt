package com.example.foldableui.feature.wallet

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.day.yen
import com.example.foldableui.ui.components.ActionPhase
import com.example.foldableui.ui.components.FoldTabs
import com.example.foldableui.ui.components.PaperButton
import com.example.foldableui.ui.components.PaperCard
import com.example.foldableui.ui.components.RoomFor
import com.example.foldableui.ui.theme.Orime

/** Moves money to the transit card. The note under the button always takes up as much room, whatever it says. */
@Composable
internal fun TopUp(wallet: WalletState, onTopUp: () -> Unit, modifier: Modifier = Modifier) {
    PaperCard(modifier.fillMaxWidth()) {
        Text("For the next train", style = Orime.type.heading)
        FoldTabs(
            options = WalletState.TOP_UPS.map(Int::yen),
            selected = WalletState.TOP_UPS.indexOf(wallet.amount),
            onSelect = { wallet.choose(WalletState.TOP_UPS[it]) },
            modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
        )
        PaperButton(
            text = "Top up ${wallet.amount.yen()}",
            onClick = onTopUp,
            modifier = Modifier.fillMaxWidth(),
            phase = wallet.toppingUp.phase,
            icon = R.drawable.ic_add_card,
            enabled = wallet.canTopUp,
        )
        RoomFor(
            listOf(TOO_LITTLE, tooMuch, leaving(wallet.held(Purse.Travel))),
            Orime.type.label,
            Modifier.padding(top = 10.dp)
        ) {
            Text(wallet.topUpNote, color = Orime.sheet.onGroundSoft, style = Orime.type.label)
        }
    }
}

private const val TOO_LITTLE = "There is not enough on the travel card."
private val tooMuch = "The transit card may not hold more than ${WalletState.TRANSIT_LIMIT.yen()}."

private fun leaving(amount: Int) = "From the travel card, which then still holds ${amount.yen()}."

private val WalletState.topUpNote: String
    get() = when {
        toppingUp.phase == ActionPhase.Done -> leaving(held(Purse.Travel))
        !fitsOnCard -> tooMuch
        !canTopUp -> TOO_LITTLE
        else -> leaving(held(Purse.Travel) - amount)
    }
