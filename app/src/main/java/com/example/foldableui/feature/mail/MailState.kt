package com.example.foldableui.feature.mail

import android.os.Bundle
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import com.example.foldableui.ui.components.PendingAction

enum class MailFilter(val label: String, val shows: (Letter) -> Boolean) {
    All("All", { true }),
    Unread("Unread", Letter::isUnread),
    Starred("Starred", Letter::isStarred),
}

/** What somebody is writing back to one letter, and how far sending it has got. */
@Stable
class Reply {
    val draft = TextFieldState()
    val sending = PendingAction()
}

/** The letter box, which letter lies open, and every reply that has been started. */
@Stable
class MailState(letters: List<Letter> = letterBox) {

    @Immutable
    private data class Archived(val letter: Letter, val index: Int)

    var letters by mutableStateOf(letters)
        private set
    var filter by mutableStateOf(MailFilter.All)
        private set

    /** What the filter found when it was chosen. Reading one of these must not take it out of the list. */
    private var found by mutableStateOf(emptySet<String>())
    private var openedId by mutableStateOf<String?>(null)
    private var archived by mutableStateOf<Archived?>(null)
    private val replies = letters.associate { it.id to Reply() }

    val opened: Letter? get() = letters.find { it.id == openedId }
    val lastArchived: Letter? get() = archived?.letter
    val unread: Int get() = letters.count(Letter::isUnread)

    /** The one worth mentioning elsewhere: the newest unread letter, or else the newest. */
    val newest: Letter? get() = letters.find(Letter::isUnread) ?: letters.firstOrNull()

    val shown: List<Letter> get() = letters.filter { filter.shows(it) || it.id in found }

    fun choose(filter: MailFilter) {
        this.filter = filter
        found = letters.filter(filter.shows).map { it.id }.toSet()
    }

    fun replyTo(id: String): Reply = replies.getValue(id)

    fun open(id: String) {
        openedId = id
        markRead(id)
    }

    fun markRead(id: String) = change(id) { it.copy(isUnread = false) }

    fun close() {
        openedId = null
    }

    fun toggleStar(id: String) = change(id) { it.copy(isStarred = !it.isStarred) }

    fun reply(id: String, text: String) {
        if (text.isBlank()) return
        change(id) { it.copy(reply = text.trim()) }
        replyTo(id).draft.takeOut(text)
    }

    fun archive(id: String) {
        val index = letters.indexOfFirst { it.id == id }
        if (index < 0) return
        archived = Archived(letters[index], index)
        letters = letters.filterNot { it.id == id }
        if (openedId == id) openedId = null
    }

    fun undoArchive() {
        val (letter, index) = archived ?: return
        letters = letters.take(index) + letter + letters.drop(index)
        archived = null
    }

    fun forgetArchived() {
        archived = null
    }

    private fun change(id: String, change: (Letter) -> Letter) {
        letters = letters.map { if (it.id == id) change(it) else it }
        archived =
            archived?.let { if (it.letter.id == id) it.copy(letter = change(it.letter)) else it }
    }

    companion object {
        /** Saves what was done with each letter, but not its text, which is the same every time. */
        val Saver: Saver<MailState, Bundle> = Saver(
            save = { mail ->
                Bundle().apply {
                    mail.letters.forEach { putBundle(it.id, it.toBundle(mail.replyTo(it.id))) }
                    putString("filter", mail.filter.name)
                    putStringArray("found", mail.found.toTypedArray())
                    putString("opened", mail.openedId)
                }
            },
            restore = { saved ->
                MailState().apply {
                    letters = letters.mapNotNull { it.restored(saved.getBundle(it.id), replyTo(it.id)) }
                    filter = MailFilter.valueOf(saved.getString("filter", MailFilter.All.name))
                    found = saved.getStringArray("found").orEmpty().toSet()
                    openedId = saved.getString("opened")
                }
            },
        )
    }
}

private fun Letter.toBundle(answer: Reply) = Bundle().apply {
    putBoolean("unread", isUnread)
    putBoolean("starred", isStarred)
    putString("reply", reply)
    putString("draft", answer.draft.text.toString())
}

/** This letter as it was [saved], or null if it had been archived. What was being written goes back into [answer]. */
private fun Letter.restored(saved: Bundle?, answer: Reply): Letter? {
    if (saved == null) return null
    answer.draft.setTextAndPlaceCursorAtEnd(saved.getString("draft", ""))
    return copy(
        isUnread = saved.getBoolean("unread"),
        isStarred = saved.getBoolean("starred"),
        reply = saved.getString("reply")
    )
}

/** Takes away what has been sent, and leaves what was typed since. */
private fun TextFieldState.takeOut(sent: String) =
    edit { if (asCharSequence().startsWith(sent)) delete(0, sent.length) }
