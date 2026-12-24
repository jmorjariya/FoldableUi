package com.example.foldableui.feature.welcome

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.app.StatusBarOver
import com.example.foldableui.day.Day
import com.example.foldableui.day.greeting
import com.example.foldableui.day.long
import com.example.foldableui.ui.components.ButtonTone
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.PaperButton
import com.example.foldableui.ui.fold.FacingMinWidth
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.fold.rememberHingeAngle
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.foldAway
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.theme.Orime
import kotlinx.coroutines.launch

/** The first fold. A flat sheet lies across the crease of the device until someone folds it into a crane. */
@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    val state = rememberWelcomeState()
    val angle by rememberHingeAngle()
    val isFacing = LocalFold.current.spread is Spread.Facing
    val front = Orime.sheet.front
    // Belongs to the screen, because the button that starts it is replaced when the device is folded.
    val scope = rememberCoroutineScope()
    val onPress: () -> Unit = { if (state.isFolded) onStart() else scope.launch { state.finish() } }
    StatusBarOver(front, navigationBar = front)
    LaunchedEffect(angle) { angle?.let { state.bend(it) } }
    Box(Modifier
        .fillMaxSize()
        .background(front)
        .foldedAcross(isFacing)) {
        FoldingSheet(state, angle)
        FoldPages(
            first = { if (isFacing) Foot { Words(state) } },
            second = {
                Foot {
                    if (isFacing) StartButton(state, onPress) else WordsAndButton(state, onPress)
                }
            },
        )
    }
}

/** Shades the ground along the crease of the device: its right half when open, its lower half when not. */
@Composable
private fun Modifier.foldedAcross(isFacing: Boolean): Modifier {
    val fold = LocalFold.current
    val crease = when (val spread = fold.spread) {
        is Spread.Facing -> spread.first / fold.window.width
        is Spread.Stacked -> spread.first / fold.window.height
        Spread.Single -> 0.5f
    }
    return drawBehind {
        val start =
            if (isFacing) Offset(size.width * crease, 0f) else Offset(0f, size.height * crease)
        drawRect(
            Color.Black,
            start,
            Size(size.width - start.x, size.height - start.y),
            alpha = 0.09f
        )
        drawRect(
            Color.White,
            size = if (isFacing) Size(start.x, size.height) else Size(size.width, start.y),
            alpha = 0.05f
        )
    }
}

/** Content that rests at the bottom of its page. */
@Composable
private fun Foot(content: @Composable () -> Unit) {
    Box(Modifier
        .fillMaxSize()
        .pagePadding(28.dp, 28.dp), Alignment.BottomStart) { content() }
}

/** Under one another on a phone, side by side on the wide lower half of a tabletop. */
@Composable
private fun WordsAndButton(state: WelcomeState, onPress: () -> Unit) {
    if (LocalFold.current.window.width >= FacingMinWidth) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(56.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Box(Modifier.weight(1f)) { Words(state) }
            Box(Modifier.weight(1f)) { StartButton(state, onPress) }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(26.dp)) {
            Box(Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())) {
                Words(
                    state
                )
            }
            StartButton(state, onPress)
        }
    }
}

/** What the sheet is before it is folded, and what it becomes after. Both keep their space throughout. */
@Composable
private fun Words(state: WelcomeState) {
    val turned =
        animateFloatAsState(if (state.isFolded) 1f else 0f, Motion.settle(), label = "words")
    val hint =
        if (state.canBend) "Bend your device, or drag the sheet, to fold it." else "Drag the sheet to fold it."
    Box(Modifier.unfoldIn(3)) {
        Paragraph(
            "Orime",
            "One day in Kyoto on twelve sheets of paper. $hint",
            isShown = !state.isFolded,
            Modifier.foldAway { turned.value })
        Paragraph(
            title = "${greeting(Day.now)}, ${Day.TRAVELLER}",
            text = "It is ${Day.date.long()}, and the maples are at their best.",
            isShown = state.isFolded,
            modifier = Modifier.foldAway { 1f - turned.value },
        )
    }
}

@Composable
private fun Paragraph(title: String, text: String, isShown: Boolean, modifier: Modifier) {
    val ink = Orime.sheet.onFront
    val spoken = if (isShown) Modifier else Modifier.clearAndSetSemantics {}
    Column(modifier.then(spoken), Arrangement.spacedBy(10.dp)) {
        FittingText(title, Orime.type.hero, Modifier.semantics { heading() }, color = ink)
        Text(text, color = ink, style = Orime.type.body.copy(lineBreak = LineBreak.Heading))
    }
}

@Composable
private fun StartButton(state: WelcomeState, onPress: () -> Unit) {
    PaperButton(
        text = if (state.isFolded) "Start the day" else "Fold it for me",
        onClick = onPress,
        modifier = Modifier
            .fillMaxWidth()
            .unfoldIn(5),
        icon = if (state.isFolded) R.drawable.ic_wb_twilight else null,
        tone = ButtonTone.Back,
    )
}
