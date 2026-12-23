package com.example.foldableui.feature.mail

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foldableui.ui.components.PendingAction

enum class MailFilter(val label: String, private val shows: (Letter) -> Boolean) {
    All("All", { true }),
    Unread("Unread", Letter::isUnread),
    Starred("Starred", Letter::isStarred);

    fun of(letters: List<Letter>): List<Letter> = letters.filter(shows)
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

    private var openedId by mutableStateOf<String?>(null)
    private var archived by mutableStateOf<Archived?>(null)
    private val replies = letters.associate { it.id to Reply() }

    val opened: Letter? get() = letters.find { it.id == openedId }
    val lastArchived: Letter? get() = archived?.letter
    val unread: Int get() = letters.count(Letter::isUnread)

    /** The one worth mentioning elsewhere: the newest unread letter, or else the newest. */
    val newest: Letter? get() = letters.find(Letter::isUnread) ?: letters.firstOrNull()

    fun shown(filter: MailFilter): List<Letter> = filter.of(letters)

    fun replyTo(id: String): Reply = replies.getValue(id)

    fun open(id: String) {
        openedId = id
        change(id) { it.copy(isUnread = false) }
    }

    fun close() {
        openedId = null
    }

    fun toggleStar(id: String) = change(id) { it.copy(isStarred = !it.isStarred) }

    fun reply(id: String, text: String) {
        if (text.isBlank()) return
        change(id) { it.copy(reply = text.trim()) }
        replyTo(id).draft.clearText()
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
    }
}
