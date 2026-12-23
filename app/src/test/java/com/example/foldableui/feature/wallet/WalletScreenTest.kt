package com.example.foldableui.feature.wallet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.app.Destination
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.runOrime
import com.example.foldableui.ui.components.PendingAction
import com.example.foldableui.ui.theme.OrimeTheme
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
    fun `a day with fewer payments moves nothing below its list`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Wallet) {
        val before = topUp().getUnclippedBoundsInRoot()

        listOf("Saturday 14 November", "Monday 16 November", "Wednesday 18 November").forEach {
            onNodeWithContentDescription(it, substring = true).performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()
            assertEquals(it, before, topUp().getUnclippedBoundsInRoot())
        }
    }

    @Test
    fun `the card is as high for every amount, whatever its note says`() {
        val almostEmpty = mapOf(Purse.Transit to 0, Purse.Cash to 0, Purse.Travel to 2_000)
        runComposeUiTest {
            var width by mutableStateOf(0.dp)
            val wallet = WalletState(balances = almostEmpty)
            setContent { OrimeTheme { Box(Modifier.width(width)) { TopUp(wallet, {}, Modifier.testTag("card")) } } }

            (180..320 step 20).forEach { dp ->
                width = dp.dp
                val heights = WalletState.TOP_UPS.map { amount ->
                    wallet.choose(amount)
                    waitForIdle()
                    onNodeWithTag("card").getUnclippedBoundsInRoot().height
                }
                assertEquals("at $width: $heights", 1, heights.distinct().size)
            }
        }
    }

    @Test
    fun `the amount cannot be changed on its way`() = runOrime(TestWindow.Unfolded, Destination.Wallet) {
        val other = onNode(hasText("¥1,000") and hasClickAction())
        mainClock.autoAdvance = false
        topUp().performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(300)

        other.performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(100)

        other.assertIsNotSelected()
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

    @Test
    fun `the note does not take the amount off twice once it has been moved`() = runOrime(TestWindow.Unfolded, Destination.Wallet) {
        mainClock.autoAdvance = false
        topUp().performClick()
        mainClock.advanceTimeBy(PendingAction.WORK_MILLIS + PendingAction.DONE_MILLIS / 2)

        onNodeWithText("From the travel card, which then still holds ¥45,210.").assertExists()
    }

    @Test
    fun `the cards are heard as a choice of one`() = runOrime(TestWindow.Unfolded, Destination.Wallet) {
        card(Purse.Cash).assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
    }
}
