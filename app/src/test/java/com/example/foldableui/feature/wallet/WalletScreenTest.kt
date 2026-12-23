package com.example.foldableui.feature.wallet

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.app.Destination
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.runOrime
import com.example.foldableui.ui.components.PendingAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class WalletScreenTest {

    @Test
    fun `a day of the week lists what was paid on it`() = runOrime(TestWindow.Unfolded, Destination.Wallet) {
        day("Thursday 19 November, ¥4,530").assertIsSelected()
        onNodeWithText("Nishiki Market").assertExists()

        day("Saturday 14 November, ¥11,900, ¥2,900 over budget").performClick()

        onNodeWithText("Indigo dyeing").assertExists()
        onNodeWithText("Nishiki Market").assertDoesNotExist()
    }

    @Test
    fun `topping up changes both balances and moves nothing`() = runOrime(TestWindow.Unfolded, Destination.Wallet) {
        onNode(hasText("¥3,000") and hasClickAction()).performScrollTo().performClick()
        fun places() = listOf(topUp(), card(Purse.Travel), card(Purse.Transit), day("Thursday 19 November, ¥4,530"))
            .map { it.getUnclippedBoundsInRoot() }
        val before = places()

        mainClock.autoAdvance = false
        topUp().performClick()
        repeat(12) {
            mainClock.advanceTimeBy(200)
            assertEquals(before, places())
        }
        mainClock.advanceTimeBy(PendingAction.DONE_MILLIS)

        onNodeWithContentDescription("Travel card, ¥45,210").assertExists()
        onNodeWithContentDescription("Transit card, ¥5,350").assertExists()
    }

    @Test
    fun `a card further back comes to the front when it is tapped`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Wallet) {
        val front = card(Purse.Travel).getUnclippedBoundsInRoot()
        card(Purse.Travel).assertIsSelected()

        card(Purse.Cash).performTouchInput { down(topCenter.copy(y = 20f)); up() }

        card(Purse.Cash).assertIsSelected()
        card(Purse.Travel).assertIsNotSelected()
        assertEquals(front, card(Purse.Cash).getUnclippedBoundsInRoot())
    }

    @Test
    fun `on a tabletop the week stands up and the cards lie below the crease`() = runOrime(TestWindow.Tabletop, Destination.Wallet) {
        assertTrue(day("Thursday 19 November, ¥4,530").getUnclippedBoundsInRoot().bottom <= 425.dp)
        assertTrue(card(Purse.Cash).getUnclippedBoundsInRoot().top >= 425.dp)
    }

    private fun ComposeUiTest.day(description: String) = onNodeWithContentDescription(description)

    private fun ComposeUiTest.card(purse: Purse) = onNode(hasContentDescription(purse.label, substring = true) and hasClickAction())

    private fun ComposeUiTest.topUp() = onNode(hasText("Top up", substring = true) and hasClickAction())
}
