package com.example.foldableui.feature.mail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.example.foldableui.app.StatusBarOver
import com.example.foldableui.ui.components.ActionPhase
import com.example.foldableui.ui.components.PaperNotice
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.LocalPage
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.motion.UnfoldOver
import com.example.foldableui.ui.theme.Orime
import kotlinx.coroutines.launch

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
            replyBox = Modifier.onGloballyPositioned { replyBox = it.boundsInRoot().center },
        )
    }
    val isOverColour = spread is Spread.Stacked || spread is Spread.Single && mail.opened != null
    StatusBarOver(if (isOverColour) Orime.sheet.front else null)
    BackHandler(spread is Spread.Single && mail.opened != null, mail::close)

    Box(Modifier.fillMaxSize()) {
        when (spread) {
            Spread.Single -> UnfoldOver(mail.opened, Orime.sheet.shadow, under = { list(null) }, over = letter)
            is Spread.Facing -> FoldPages(first = { list(beside) }, second = { beside?.let { letter(it) } })
            is Spread.Stacked -> FoldPages(first = { beside?.let { letter(it) } }, second = { list(beside) })
        }
        PlaneFlight(current?.let { mail.replyTo(it.id).sending.phase } ?: ActionPhase.Idle) { replyBox }
        PaperNotice(
            text = mail.lastArchived?.let { "Archived the letter from ${it.from.name}" },
            action = "Undo",
            onAction = mail::undoArchive,
            onGone = mail::forgetArchived,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 14.dp, end = 14.dp, bottom = LocalPage.current.bottom + 8.dp),
        )
    }
}

private suspend fun MailState.send(id: String) {
    val reply = replyTo(id)
    val text = reply.draft.text.toString()
    reply.sending.perform { reply(id, text) }
}
