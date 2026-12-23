package com.example.foldableui.feature.mail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MailStateTest {

    private val mail = MailState()
    private val first = mail.letters.first()

    @Test
    fun `opening a letter marks only that one as read`() {
        val unread = mail.unread

        mail.open(first.id)

        assertEquals(unread - 1, mail.unread)
        assertFalse(mail.letters.first().isUnread)
    }

    @Test
    fun `an archived letter closes and leaves the list, and undoing puts it back where it was`() {
        val before = mail.letters
        mail.open(before[2].id)
        val opened = mail.letters

        mail.archive(before[2].id)
        assertNull(mail.opened)
        assertEquals(before.size - 1, mail.letters.size)
        assertEquals(before[2].id, mail.lastArchived?.id)

        mail.undoArchive()
        assertEquals(opened, mail.letters)
        assertNull(mail.lastArchived)
    }

    @Test
    fun `a filter shows only the letters it names`() {
        mail.toggleStar(first.id)

        assertTrue(mail.shown(MailFilter.Starred).all { it.isStarred })
        assertTrue(first.id in mail.shown(MailFilter.Starred).map { it.id })
        assertEquals(mail.unread, mail.shown(MailFilter.Unread).size)
        assertEquals(mail.letters, mail.shown(MailFilter.All))
    }

    @Test
    fun `a reply that is only blanks is not sent`() {
        mail.reply(first.id, "  \n ")
        assertNull(mail.letters.first().reply)

        mail.reply(first.id, " On my way ")
        assertEquals("On my way", mail.letters.first().reply)
    }
}
