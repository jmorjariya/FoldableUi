package com.example.foldableui.feature.mail

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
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

        mail.choose(MailFilter.Starred)
        assertTrue(mail.shown.all { it.isStarred })
        assertTrue(first.id in mail.shown.map { it.id })

        mail.choose(MailFilter.Unread)
        assertEquals(mail.unread, mail.shown.size)

        mail.choose(MailFilter.All)
        assertEquals(mail.letters, mail.shown)
    }

    @Test
    fun `a reply that is only blanks is not sent`() {
        mail.reply(first.id, "  \n ")
        assertNull(mail.letters.first().reply)

        mail.reply(first.id, " On my way ")
        assertEquals("On my way", mail.letters.first().reply)
    }

    @Test
    fun `a reply still arrives when its letter is archived on the way`() {
        mail.archive(first.id)
        mail.reply(first.id, "On my way")

        mail.undoArchive()

        assertEquals("On my way", mail.letters.first().reply)
    }

    @Test
    fun `what is typed while a reply is being sent stays for the next one`() {
        val draft = mail.replyTo(first.id).draft
        draft.setTextAndPlaceCursorAtEnd("On my way. I will bring tea")

        mail.reply(first.id, "On my way.")

        assertEquals("I will bring tea", draft.text.toString().trim())
    }

    @Test
    fun `reading a letter leaves the filtered list as it is until a filter is chosen again`() {
        mail.choose(MailFilter.Unread)
        val before = mail.shown.map { it.id }

        mail.open(before.first())
        assertEquals(before, mail.shown.map { it.id })

        mail.choose(MailFilter.Unread)
        assertEquals(before.drop(1), mail.shown.map { it.id })
    }
}
