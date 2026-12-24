package com.example.foldableui.feature.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.foldableui.day.Day
import com.example.foldableui.day.long
import com.example.foldableui.day.yen
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.Meter
import com.example.foldableui.ui.components.RollingText
import com.example.foldableui.ui.components.onlyRoom
import com.example.foldableui.ui.motion.Replacing
import com.example.foldableui.ui.motion.ScreenEntrance
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SmallShape

/** The one number most people open a wallet for. */
@Composable
internal fun LeftToday(wallet: WalletState, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        RollingText(wallet.leftToday.yen(), Orime.type.hero)
        Text(
            "left of today's ${wallet.dailyBudget.yen()}",
            color = Orime.sheet.onGroundSoft,
            style = Orime.type.body
        )
        val used = wallet.spentOn(Day.date) / wallet.dailyBudget.toFloat()
        Meter(used, "Budget used today", Modifier.padding(top = 12.dp))
    }
}

/**
 * Everything paid on the day chosen in the chart. A new list unfolds row by row each time, in the
 * room that the longest one needs, so that nothing below it moves.
 */
@Composable
internal fun PaymentList(wallet: WalletState, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Replacing(wallet.day.long(), Modifier.weight(1f)) {
                Text(
                    it,
                    Modifier.fillMaxWidth(),
                    style = Orime.type.heading
                )
            }
            RollingText(wallet.spentOn(wallet.day).yen(), Orime.type.heading)
        }
        Box {
            wallet.week.forEach { Payments(wallet.paymentsOn(it), Modifier.onlyRoom()) }
            key(wallet.day) {
                ScreenEntrance { Payments(wallet.paymentsOn(wallet.day)) }
            }
        }
    }
}

@Composable
private fun Payments(payments: List<Payment>, modifier: Modifier = Modifier) {
    Column(modifier.padding(top = 6.dp)) {
        payments.forEachIndexed { index, payment -> PaymentRow(payment, Modifier.unfoldIn(index)) }
    }
}

@Composable
private fun PaymentRow(payment: Payment, modifier: Modifier) {
    val sheet = Orime.sheet
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(vertical = 6.dp),
        Arrangement.spacedBy(14.dp),
        Alignment.CenterVertically,
    ) {
        Box(Modifier
            .size(42.dp)
            .clip(SmallShape)
            .background(sheet.raised), Alignment.Center) {
            Icon(
                painterResource(payment.kind.icon),
                contentDescription = null,
                Modifier.size(22.dp),
                tint = sheet.mark
            )
        }
        Column(Modifier.weight(1f)) {
            FittingText(payment.title, Orime.type.heading)
            Text(payment.from.label, color = sheet.onGroundSoft, style = Orime.type.label)
        }
        Text(payment.amount.yen(), style = Orime.type.heading)
    }
}
