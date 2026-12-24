package com.example.foldableui.feature.mail

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foldableui.day.Person
import com.example.foldableui.ui.components.ChipRow
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.PageTitle
import com.example.foldableui.ui.components.paperShadow
import com.example.foldableui.ui.fold.LazyPage
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.theme.CardShape
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.colors

/** Rows below this one are out of sight when the screen opens, so they need not wait their turn. */
private const val LAST_TO_UNFOLD = 7

/** The letter box. [selected] is the letter lying open beside it, if there is room for one. */
@Composable
internal fun LetterList(
    mail: MailState,
    selected: Letter?,
    scroll: LazyGridState,
    modifier: Modifier = Modifier
) {
    val letters = mail.shown
    LazyPage(modifier, scroll) {
        item(key = "title") {
            PageTitle("Mail", unreadLetters(mail.unread), Modifier.unfoldIn(0))
        }
        item(key = "filter") {
            ChipRow(
                MailFilter.entries.map { it.label },
                mail.filter.ordinal,
                { mail.choose(MailFilter.entries[it]) },
                Modifier.unfoldIn(1)
            )
        }
        itemsIndexed(letters, key = { _, letter -> letter.id }) { index, letter ->
            LetterRow(
                letter = letter,
                isSelected = letter.id == selected?.id,
                onOpen = { mail.open(letter.id) },
                onArchive = { mail.archive(letter.id) },
                modifier = Modifier
                    .animateItem(placementSpec = Motion.glide())
                    .unfoldIn((index + 2).coerceAtMost(LAST_TO_UNFOLD)),
            )
        }
        if (letters.isEmpty()) item(key = "empty") { Empty(mail.filter) }
    }
}

private fun unreadLetters(count: Int) = when (count) {
    0 -> "Everything has been read"
    1 -> "1 letter to read"
    else -> "$count letters to read"
}

@Composable
private fun Empty(filter: MailFilter) {
    val text = when (filter) {
        MailFilter.All -> "The letter box is empty."
        MailFilter.Unread -> "You have read everything."
        MailFilter.Starred -> "Star a letter to keep it here."
    }
    Text(
        text,
        Modifier.padding(vertical = 24.dp),
        color = Orime.sheet.onGroundSoft,
        style = Orime.type.body
    )
}

@Composable
private fun LetterRow(
    letter: Letter,
    isSelected: Boolean,
    onOpen: () -> Unit,
    onArchive: () -> Unit,
    modifier: Modifier
) {
    val sheet = Orime.sheet
    val paper by animateColorAsState(
        if (isSelected) sheet.front else sheet.raised,
        Motion.settle(),
        label = "paper"
    )
    val ink by animateColorAsState(
        if (isSelected) sheet.onFront else sheet.onGround,
        Motion.settle(),
        label = "ink"
    )
    val soft by animateColorAsState(
        if (isSelected) sheet.onFront else sheet.onGroundSoft,
        Motion.settle(),
        label = "soft"
    )
    Row(
        modifier
            .fillMaxWidth()
            .foldAwayToArchive(onArchive)
            .clickable(onClickLabel = "Open the letter", role = Role.Button, onClick = onOpen)
            .semantics {
                selected = isSelected
                customActions = listOf(CustomAccessibilityAction("Archive") { onArchive(); true })
            }
            .paperShadow()
            .clip(CardShape)
            .background(paper)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Portrait(letter.from, Modifier.size(46.dp))
        Column(Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    letter.from.name,
                    Modifier.weight(1f, fill = false),
                    soft,
                    style = Orime.type.label
                )
                if (letter.isUnread) UnreadDot(if (isSelected) ink else sheet.mark)
            }
            FittingText(letter.subject, Orime.type.heading, color = ink)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    letter.body.first(),
                    Modifier.weight(1f),
                    soft,
                    style = Orime.type.body,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(letter.received, color = soft, style = Orime.type.small)
            }
        }
    }
}

@Composable
private fun UnreadDot(color: Color) =
    Box(Modifier
        .size(9.dp)
        .semantics { contentDescription = "Not read yet" }
        .background(color, CircleShape))

/** The origami figure that stands for somebody, folded from their own paper. */
@Composable
internal fun Portrait(person: Person, modifier: Modifier = Modifier) {
    val dark = Orime.paper.isDark
    FoldedPaper(person.figure, modifier, remember(person, dark) { person.sheet.colors(dark) })
}
