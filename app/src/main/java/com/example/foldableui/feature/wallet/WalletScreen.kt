package com.example.foldableui.feature.wallet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.Page
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.fold.WideColumns
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.motion.unfoldIn
import kotlinx.coroutines.launch

/** The upper half of a flip phone has room to spare; the upper half of a tablet has not. */
private val TallChart = 190.dp
private val LowChart = 148.dp

/** The cards on one page and what they were used for on the other. */
@Composable
fun WalletScreen(wallet: WalletState) {
    val scope = rememberCoroutineScope()
    val topUp: () -> Unit = { scope.launch { wallet.topUp() } }
    when (LocalFold.current.spread) {
        Spread.Single -> Page {
            LeftToday(wallet, Modifier.unfoldIn(0))
            CardStack(wallet, Modifier.unfoldIn(1))
            WeekChart(wallet, Modifier.unfoldIn(3))
            PaymentList(wallet, Modifier.unfoldIn(4))
            TopUp(wallet, topUp, Modifier.unfoldIn(5))
        }

        is Spread.Facing -> FoldPages(
            first = { CardsPage(wallet, topUp) },
            second = { SpendingPage(wallet) })

        // The week stands up where it can be read, the cards lie flat where they can be reached.
        is Spread.Stacked -> FoldPages(
            first = {
                if (hasWidePages) WideSpendingPage(wallet) else ChartPage(
                    wallet,
                    TallChart
                )
            },
            second = {
                if (hasWidePages) WideCardsPage(wallet, topUp) else CardsPage(
                    wallet,
                    topUp,
                    showsPayments = true
                )
            },
        )
    }
}

@Composable
private fun CardsPage(wallet: WalletState, onTopUp: () -> Unit, showsPayments: Boolean = false) {
    Page {
        CardStack(wallet, Modifier.unfoldIn(0))
        if (showsPayments) PaymentList(wallet, Modifier.unfoldIn(2))
        TopUp(wallet, onTopUp, Modifier.unfoldIn(3))
    }
}

@Composable
private fun WideCardsPage(wallet: WalletState, onTopUp: () -> Unit) = WideColumns(
    first = { Page { CardStack(wallet, Modifier.unfoldIn(2)) } },
    second = { Page { TopUp(wallet, onTopUp, Modifier.unfoldIn(3)) } },
)

@Composable
private fun SpendingPage(wallet: WalletState) {
    Page {
        LeftToday(wallet, Modifier.unfoldIn(1))
        WeekChart(wallet, Modifier.unfoldIn(2))
        PaymentList(wallet, Modifier.unfoldIn(3))
    }
}

@Composable
private fun ChartPage(wallet: WalletState, chartHeight: Dp) {
    Page(spacing = 10.dp) {
        LeftToday(wallet, Modifier.unfoldIn(0))
        WeekChart(wallet, Modifier.unfoldIn(1), chartHeight)
    }
}

@Composable
private fun WideSpendingPage(wallet: WalletState) =
    WideColumns(
        first = { ChartPage(wallet, LowChart) },
        second = { Page { PaymentList(wallet, Modifier.unfoldIn(1)) } })
