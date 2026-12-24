package com.example.foldableui.feature.wallet

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foldableui.day.Day
import com.example.foldableui.ui.components.ActionPhase
import com.example.foldableui.ui.components.PendingAction
import java.time.LocalDate

private const val DAYS_SHOWN = 7

/** What the cards hold, what has been spent, and the top-up that is being made. */
@Stable
class WalletState(
    val dailyBudget: Int = 9_000,
    balances: Map<Purse, Int> = mapOf(
        Purse.Transit to 2_350,
        Purse.Cash to 13_500,
        Purse.Travel to 48_210
    ),
    private val payments: List<Payment> = weekOfPayments,
) {
    var balances: Map<Purse, Int> by mutableStateOf(balances)
        private set

    /** From the back of the wallet to the front. */
    var order: List<Purse> by mutableStateOf(Purse.entries.toList())
        private set
    var day: LocalDate by mutableStateOf(Day.date)
    var amount by mutableIntStateOf(TOP_UPS[1])
        private set
    val toppingUp = PendingAction()

    val week: List<LocalDate> = List(DAYS_SHOWN) { Day.date.minusDays(DAYS_SHOWN - 1L - it) }
    val front: Purse get() = order.last()
    val leftToday: Int get() = (dailyBudget - spentOn(Day.date)).coerceAtLeast(0)
    val fitsOnCard: Boolean get() = held(Purse.Transit) + amount <= TRANSIT_LIMIT
    val canTopUp: Boolean get() = fitsOnCard && held(Purse.Travel) >= amount

    fun held(purse: Purse): Int = balances.getValue(purse)

    fun paymentsOn(date: LocalDate): List<Payment> = payments.filter { it.date == date }

    fun spentOn(date: LocalDate): Int = paymentsOn(date).sumOf { it.amount }

    fun bringForward(purse: Purse) {
        order = order - purse + purse
    }

    /** Sets how much to move. Once it is on its way that can no longer be changed. */
    fun choose(amount: Int) {
        if (toppingUp.phase == ActionPhase.Idle) this.amount = amount
    }

    /** Moves [amount] from the travel card to the transit card. That is not spending, so the budget stays as it is. */
    suspend fun topUp() {
        if (!canTopUp) return
        val moved = amount
        toppingUp.perform {
            balances = balances + mapOf(
                Purse.Travel to held(Purse.Travel) - moved,
                Purse.Transit to held(Purse.Transit) + moved,
            )
        }
    }

    companion object {
        /** The most a transit card may hold, as printed on the back of a real one. */
        const val TRANSIT_LIMIT = 20_000
        val TOP_UPS = listOf(1_000, 3_000, 5_000)
    }
}
