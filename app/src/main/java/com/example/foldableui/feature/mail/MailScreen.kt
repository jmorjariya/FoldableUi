package com.example.foldableui.feature.mail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.example.foldableui.app.StatusBarOver
import com.example.foldableui.ui.components.ActionPhase
import com.example.foldableui.ui.components.PaperNotice
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.motion.ItemEntrance
import com.example.foldableui.ui.motion.UnfoldOver
import com.example.foldableui.ui.theme.Orime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val READING_MILLIS = 3000L

/** Letters and the one being read: one after the other on a phone, both at once around a crease. */
@Composable
fun MailScreen(mail: MailState) {
    val spread = LocalFold.current.spread
    val scope = rememberCoroutineScope()
    val scroll = rememberLazyGridState()
    var replyBox by remember { mutableStateOf(Offset.Zero) }
    // Beside the list there is always a letter to look at, even before one has been picked.
    val beside = mail.opened ?: mail.letters.firstOrNull()
    val current = if (spread is Spread.Single) mail.opened else beside

    val list = @Composable { selected: Letter? -> LetterList(mail, selected, scroll) }
    val letter = @Composable { letter: Letter ->
        LetterPage(
            letter = letter,
            mail = mail,
            onSend = { scope.launch { mail.send(letter.id) } },
            onReplyPlaced = { replyBox = it },
        )
    }
    val isOverColour = spread is Spread.Stacked || spread is Spread.Single && mail.opened != null
    StatusBarOver(if (isOverColour) Orime.sheet.front else null)
    BackHandler(spread is Spread.Single && mail.opened != null, mail::close)
    ReadAfterAWhile(current, mail::markRead)
    OpenOnceAnswered(current.takeIf { mail.opened == null }, mail)

    Box(Modifier.fillMaxSize()) {
        when (spread) {
            Spread.Single -> UnfoldOver(
                mail.opened,
                Orime.sheet.shadow,
                under = { list(null) },
                over = letter
            )

            is Spread.Facing -> FoldPages(
                first = { list(beside) },
                second = { OpenLetter(beside, letter) })

            is Spread.Stacked -> FoldPages(
                first = { OpenLetter(beside, letter) },
                second = { list(beside) })
        }
        PlaneFlight(current?.let { mail.replyTo(it.id).sending.phase }
            ?: ActionPhase.Idle) { replyBox }
        PaperNotice(
            text = mail.lastArchived?.let { "Archived the letter from ${it.from.name}" },
            action = "Undo",
            onAction = mail::undoArchive,
            onGone = mail::forgetArchived,
            about = mail.lastArchived?.id,
        )
    }
}

/** The letter beside the list. When another one is picked, it unfolds in its place. */
@Composable
private fun OpenLetter(letter: Letter?, content: @Composable (Letter) -> Unit) =
    ItemEntrance(letter?.id) { letter?.let { content(it) } }

/** A letter that nobody picked, but which lies open beside the list, has been read after a while. */
@Composable
private fun ReadAfterAWhile(letter: Letter?, onRead: (String) -> Unit) =
    LaunchedEffect(letter?.id) {
        delay(READING_MILLIS)
        letter?.let { onRead(it.id) }
    }

/** Writing back to a letter that nobody picked picks it, so that it stays in sight when the device is closed. */
@Composable
private fun OpenOnceAnswered(letter: Letter?, mail: MailState) = LaunchedEffect(letter?.id) {
    val draft = letter?.let { mail.replyTo(it.id).draft } ?: return@LaunchedEffect
    snapshotFlow { draft.text.toString() }.drop(1).first()
    mail.open(letter.id)
}

private suspend fun MailState.send(id: String) {
    val reply = replyTo(id)
    val text = reply.draft.text.toString()
    reply.sending.perform { reply(id, text) }
}
