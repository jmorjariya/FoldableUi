package com.example.foldableui.feature.reader

import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class PageTurnTest {

    private var page = 0

    private fun ComposeUiTest.pages(): PageTurn {
        lateinit var turn: PageTurn
        setContent { turn = PageTurn(rememberCoroutineScope(), canTurn = { true }, onTurned = { page += it }) }
        waitForIdle()
        mainClock.autoAdvance = false
        return turn
    }

    @Test
    fun `a tap while a page falls back turns one page, not two`() = runComposeUiTest {
        val turn = pages()
        turn.drag(0.4f)
        mainClock.advanceTimeBy(50)
        turn.letGo(flick = 0)
        mainClock.advanceTimeBy(50)
        assertTrue("${turn.turned}", turn.turned in 0.01f..0.4f)

        turn.turn(1)
        mainClock.advanceTimeBy(3_000)

        assertEquals(1, page)
    }

    @Test
    fun `two quick taps turn two pages`() = runComposeUiTest {
        val turn = pages()
        turn.turn(1)
        mainClock.advanceTimeBy(200)

        turn.turn(1)
        mainClock.advanceTimeBy(3_000)

        assertEquals(2, page)
    }
}
