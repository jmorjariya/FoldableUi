package com.example.foldableui.app

import com.example.foldableui.app.Destination.Calendar
import com.example.foldableui.app.Destination.Mail
import com.example.foldableui.app.Destination.Pack
import com.example.foldableui.app.Destination.Today
import com.example.foldableui.app.Destination.Wallet
import com.example.foldableui.app.Destination.Welcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigatorTest {

    @Test
    fun `dock screens replace each other and keep today underneath`() {
        val navigator = Navigator(listOf(Today))

        navigator.open(Mail)
        navigator.open(Calendar)

        assertEquals(listOf(Today, Calendar), navigator.backStack)
        assertFalse(navigator.isReturning)
    }

    @Test
    fun `a sheet opened from the pack goes back to the pack`() {
        val navigator = Navigator(listOf(Today))
        navigator.open(Pack)
        navigator.open(Wallet)
        assertEquals(listOf(Today, Pack, Wallet), navigator.backStack)

        navigator.back()

        assertEquals(Pack, navigator.current)
        assertTrue(navigator.isReturning)
    }

    @Test
    fun `opening a screen that lies underneath returns to it instead of adding a copy`() {
        val navigator = Navigator(listOf(Today, Pack, Wallet))

        navigator.open(Today)

        assertEquals(listOf(Today), navigator.backStack)
        assertTrue(navigator.isReturning)
    }

    @Test
    fun `welcome is not left underneath once the day has started`() {
        val navigator = Navigator(listOf(Welcome))

        navigator.open(Today)

        assertEquals(listOf(Today), navigator.backStack)
        assertFalse(navigator.isReturning)
    }

    @Test
    fun `back on the last screen changes nothing`() {
        val navigator = Navigator(listOf(Today))

        navigator.back()

        assertEquals(listOf(Today), navigator.backStack)
    }

    @Test
    fun `every screen has its own sheet of paper except today and welcome which share one`() {
        val sheets = Destination.entries.filter { it != Pack && it != Welcome }.map { it.sheet }

        assertEquals(sheets.size, sheets.toSet().size)
        assertEquals(12, sheets.size)
    }
}
