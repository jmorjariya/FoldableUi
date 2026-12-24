package com.example.foldableui.feature.mail

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.day.Day
import com.example.foldableui.day.clock
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.PagePanel
import com.example.foldableui.ui.components.PaperIconButton
import com.example.foldableui.ui.components.PaperIconToggle
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.LocalPage
import com.example.foldableui.ui.fold.PageInsets
import com.example.foldableui.ui.fold.PageMargin
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.fold.fadeUnderBars
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.fold.keepClearOfKeyboard
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.paper.Creases
import com.example.foldableui.ui.paper.creased
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime

private val FlapDepth = 26.dp
private val SeamFade = 72.dp

/** One letter: who it is from on the flap of its envelope, what it says, and room to write back. */
@Composable
internal fun LetterPage(
    letter: Letter,
    mail: MailState,
    onSend: () -> Unit,
    onReplyPlaced: (Offset) -> Unit
) {
    val isAlone = LocalFold.current.spread is Spread.Single
    PagePanel(background = Modifier.background(Orime.sheet.ground)) {
        Column(Modifier.fillMaxSize()) {
            LetterActions(letter, mail, showsBack = isAlone)
            if (hasWidePages) {
                WideLetter(letter, mail, onSend, onReplyPlaced, Modifier.weight(1f))
            } else {
                LetterAndReply(letter, mail, onSend, onReplyPlaced, Modifier.weight(1f)) {
                    Sender(letter, Modifier.envelopeFlap())
                }
            }
        }
    }
}

@Composable
private fun WideLetter(
    letter: Letter,
    mail: MailState,
    onSend: () -> Unit,
    onReplyPlaced: (Offset) -> Unit,
    modifier: Modifier
) {
    Row(modifier) {
        Envelope(letter, Modifier
            .weight(1f)
            .fillMaxHeight())
        LetterAndReply(letter, mail, onSend, onReplyPlaced, Modifier.weight(1f)) {}
    }
}

/** Beside the letter there is room for the whole envelope, with its sender large in the corner. */
@Composable
private fun Envelope(letter: Letter, modifier: Modifier) {
    Box(modifier.envelopePaper()) {
        Portrait(letter.from, Modifier
            .align(Alignment.BottomEnd)
            .padding(PageMargin)
            .size(150.dp))
        Sender(letter, Modifier.padding(PageMargin))
    }
}

/** Always at the top in the colour of the envelope, so the status bar never lies over moving text. */
@Composable
private fun LetterActions(letter: Letter, mail: MailState, showsBack: Boolean) {
    val sheet = Orime.sheet
    CompositionLocalProvider(LocalContentColor provides sheet.onFront) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(sheet.front)
                .padding(top = LocalPage.current.top + 6.dp, start = 8.dp, end = 8.dp),
        ) {
            if (showsBack) PaperIconButton(R.drawable.ic_arrow_back, "Back", mail::close)
            Spacer(Modifier.weight(1f))
            PaperIconToggle(
                checked = letter.isStarred,
                onCheckedChange = { mail.toggleStar(letter.id) },
                icon = R.drawable.ic_star,
                checkedIcon = R.drawable.ic_star_fill,
                label = "Star",
                checkedTint = sheet.onFront,
            )
            PaperIconButton(R.drawable.ic_archive, "Archive", { mail.archive(letter.id) })
        }
    }
}

@Composable
private fun Sender(letter: Letter, modifier: Modifier) {
    CompositionLocalProvider(LocalContentColor provides Orime.sheet.onFront) {
        Column(modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            Row(Modifier.unfoldIn(1), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Portrait(letter.from, Modifier.size(52.dp))
                Column {
                    Text(letter.from.name, style = Orime.type.heading)
                    Text(letter.received, style = Orime.type.label)
                }
            }
            FittingText(letter.subject, Orime.type.display, Modifier.unfoldIn(2))
        }
    }
}

@Composable
private fun LetterAndReply(
    letter: Letter,
    mail: MailState,
    onSend: () -> Unit,
    onReplyPlaced: (Offset) -> Unit,
    modifier: Modifier,
    header: @Composable () -> Unit,
) {
    val scroll = rememberLetterScroll(letter)
    // On a tabletop the keyboard has the lower half to itself, so the letter above it stays as it is.
    val isAboveKeyboard = LocalFold.current.spread is Spread.Stacked
    Column(if (isAboveKeyboard) modifier else modifier.keepClearOfKeyboard()) {
        val fade = Modifier.fadeUnderBars(
            { 0f },
            { (scroll.maxValue - scroll.value).toFloat() },
            PageInsets()
        )
        Column(Modifier
            .weight(1f)
            .then(fade)
            .verticalScroll(scroll)) {
            header()
            Body(letter)
        }
        ReplyBox(
            mail.replyTo(letter.id),
            onSend,
            Modifier.onGloballyPositioned { onReplyPlaced(it.boundsInRoot().center) })
    }
}

/** Every letter begins at its top. Only a reply that arrives while its letter lies open is scrolled to. */
@Composable
private fun rememberLetterScroll(letter: Letter): ScrollState = key(letter.id) {
    val scroll = rememberScrollState()
    val firstReply = remember { letter.reply }
    LaunchedEffect(letter.reply) {
        if (letter.reply == firstReply) return@LaunchedEffect
        withFrameNanos {} // The reply only has a place on the page from the next frame on.
        scroll.animateScrollTo(scroll.maxValue, Motion.settle())
    }
    scroll
}

@Composable
private fun Body(letter: Letter) {
    Column(Modifier.padding(PageMargin), Arrangement.spacedBy(14.dp)) {
        letter.body.forEachIndexed { index, paragraph ->
            Text(paragraph, Modifier.unfoldIn(index + 3), style = Orime.type.body)
        }
        if (letter.reply != null) YourReply(letter.reply)
    }
}

@Composable
private fun YourReply(text: String) {
    val sheet = Orime.sheet
    CompositionLocalProvider(LocalContentColor provides sheet.onBack) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(ControlShape)
                .creased(sheet.back, Creases.Slant)
                .padding(16.dp),
            Arrangement.spacedBy(4.dp),
        ) {
            Text("You wrote back at ${Day.now.clock()}", style = Orime.type.label)
            Text(text, style = Orime.type.body)
        }
    }
}

@Composable
private fun Modifier.envelopeFlap(): Modifier =
    clip(FlapShape(FlapDepth))
        .envelopePaper()
        .padding(start = PageMargin, end = PageMargin, top = 4.dp, bottom = FlapDepth + 16.dp)

/** Starts in the flat colour of the bar above it, so the two read as one piece of paper. */
@Composable
private fun Modifier.envelopePaper(): Modifier {
    val front = Orime.sheet.front
    return creased(front, Creases.Slant).drawBehind {
        drawRect(
            Brush.verticalGradient(
                listOf(front, front.copy(alpha = 0f)),
                endY = SeamFade.toPx()
            )
        )
    }
}

/** The opened flap of an envelope: straight sides that run down to a point in the middle. */
private class FlapShape(private val depth: Dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val shoulder = size.height - with(density) { depth.toPx() }
        return Outline.Generic(
            Path().apply {
                lineTo(size.width, 0f)
                lineTo(size.width, shoulder)
                lineTo(size.width / 2, size.height)
                lineTo(0f, shoulder)
                close()
            },
        )
    }
}
