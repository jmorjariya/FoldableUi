package com.example.foldableui.feature.wallet

import com.example.foldableui.day.Day
import com.example.foldableui.ui.components.PendingAction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WalletStateTest {

    private val wallet = WalletState()

    @Test
    fun `the week runs up to today, and each day is the sum of what was paid`() {
        assertEquals(7, wallet.week.size)
        assertEquals(Day.date, wallet.week.last())
        assertEquals(listOf(7_240, 11_900, 5_310, 3_980, 8_450, 12_600, 4_530), wallet.week.map(wallet::spentOn))
        assertTrue(wallet.week.all { date -> wallet.paymentsOn(date).sumOf { it.amount } == wallet.spentOn(date) })
    }

    @Test
    fun `every day lists as many payments, so none leaves a gap`() {
        assertEquals(1, wallet.week.map { wallet.paymentsOn(it).size }.distinct().size)
    }

    @Test
    fun `what is left for today is the budget without what was spent`() {
        assertEquals(4_470, wallet.leftToday)
    }

    @Test
    fun `nothing is left, rather than less than nothing, once the budget is gone`() {
        assertEquals(0, WalletState(dailyBudget = 4_000).leftToday)
    }

    @Test
    fun `a top-up moves money between the cards and spends none of it`() = runTest {
        val before = wallet.balances.values.sum()
        wallet.choose(3_000)

        wallet.topUp()

        assertEquals(45_210, wallet.balances[Purse.Travel])
        assertEquals(5_350, wallet.balances[Purse.Transit])
        assertEquals(before, wallet.balances.values.sum())
        assertEquals(4_470, wallet.leftToday)
    }

    @Test
    fun `pressing twice tops up once`() = runTest {
        wallet.choose(1_000)

        repeat(2) { launch { wallet.topUp() } }
        advanceTimeBy(60_000)

        assertEquals(3_350, wallet.balances[Purse.Transit])
    }

    @Test
    fun `the transit card never holds more than it may`() = runTest {
        wallet.choose(5_000)

        repeat(3) { wallet.topUp() }
        assertEquals(17_350, wallet.balances[Purse.Transit])
        assertFalse(wallet.canTopUp)

        wallet.topUp()
        assertEquals(17_350, wallet.balances[Purse.Transit])
    }

    @Test
    fun `a card can only give what is on it`() = runTest {
        val poor = WalletState(balances = mapOf(Purse.Travel to 900, Purse.Transit to 0, Purse.Cash to 0))
        poor.choose(1_000)

        poor.topUp()

        assertFalse(poor.canTopUp)
        assertEquals(900, poor.balances[Purse.Travel])
    }

    @Test
    fun `the amount stays what it was while it is being moved`() = runTest {
        wallet.choose(5_000)
        val moving = launch { wallet.topUp() }
        advanceTimeBy(PendingAction.WORK_MILLIS / 2)

        wallet.choose(1_000)
        assertEquals(5_000, wallet.amount)

        moving.join()
        wallet.choose(1_000)
        assertEquals(1_000, wallet.amount)
    }
}
