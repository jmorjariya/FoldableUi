package com.example.foldableui.feature.reader

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.components.DogEarShape
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.drawEar
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.theme.Orime

private val PageRadius = 18.dp
private val EarSize = 34.dp
private val SpineShade = 40.dp

private val numerals = listOf("I", "II", "III", "IV", "V", "VI", "VII")
private val chapterFigures =
    with(Figures) { listOf(Bowl, FortuneTeller, Koi, House, Sun, Butterfly, Crane) }

internal fun numeral(chapter: Int): String = numerals[chapter]

/** Which edges of a page run into the spine, and so have no rounded corners but a soft shadow. */
internal enum class Spine { None, Start, End, Top, Bottom }

/** One printed page: text, page number, and a corner that can be folded over to find it again. */
@Composable
internal fun PagePaper(
    page: BookPage?,
    book: TypesetBook,
    frame: BookFrame,
    titleHeight: Dp,
    spine: Spine,
    isMarked: Boolean,
    onMark: () -> Unit,
    describe: SemanticsPropertyReceiver.() -> Unit,
) {
    val sheet = Orime.sheet
    val ear by animateDpAsState(if (isMarked) EarSize else 0.dp, Motion.settle(), label = "ear")
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()
                if (ear > 1.dp) drawEar(ear.toPx(), sheet.front)
            }
            .clip(spine.shape())
            .clip(DogEarShape(0.01.dp, ear.coerceAtLeast(0.dp)))
            .background(sheet.raised)
            .spineShade(spine),
    ) {
        if (page == null) return@Box
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .width(frame.column.width)
                .padding(top = TopMargin)
        ) {
            if (page.number == 1) ChapterOpening(
                page.chapter,
                book.title(page.chapter),
                Modifier.height(titleHeight)
            )
            PageText(page, book.layout(page.chapter), book.text(page.chapter), describe)
        }
        Text(
            text = "${page.number}",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
            color = sheet.onGroundSoft,
            style = Orime.type.small,
        )
        CornerToFold(page.number, isMarked, onMark)
    }
}

@Composable
private fun ChapterOpening(chapter: Int, title: String, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(numeral(chapter), color = Orime.sheet.onGroundSoft, style = Orime.type.heading)
            FittingText(title, Orime.type.display)
        }
        FoldedPaper(chapterFigures[chapter], Modifier.size(84.dp))
    }
}

/** Shows only the lines of this page from a layout of the whole chapter, so nothing can be lost between pages. */
@Composable
private fun PageText(
    page: BookPage,
    layout: TextLayoutResult,
    text: AnnotatedString,
    describe: SemanticsPropertyReceiver.() -> Unit,
) {
    val ink = Orime.sheet.onGround
    Canvas(
        Modifier
            .fillMaxSize()
            .semantics {
                this.text = AnnotatedString(text.spoken(page.start, page.end))
                describe()
            },
    ) {
        val top = layout.getLineTop(page.lines.first)
        val overhang = 6.dp.toPx()
        clipRect(
            -overhang,
            0f,
            size.width + overhang,
            layout.getLineBottom(page.lines.last) - top
        ) {
            drawText(layout, ink, Offset(0f, -top))
        }
    }
}

@Composable
private fun BoxScope.CornerToFold(pageNumber: Int, isMarked: Boolean, onMark: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .size(56.dp)
            .toggleable(
                isMarked,
                interactionSource = null,
                indication = null,
                role = Role.Checkbox
            ) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onMark()
            }
            .semantics { contentDescription = "Bookmark page $pageNumber" }
            .cornerHint(isMarked),
    )
}

/** A faint line where the corner would fold, so there is something to aim for. */
@Composable
private fun Modifier.cornerHint(isMarked: Boolean): Modifier {
    val line = Orime.sheet.line
    return drawBehind {
        if (isMarked) return@drawBehind
        val fold = EarSize.toPx()
        drawLine(line, Offset(size.width - fold, 0f), Offset(size.width, fold), 1.5.dp.toPx())
    }
}

private fun Spine.shape(): RoundedCornerShape {
    fun corner(vararg spines: Spine) = if (this in spines) 0.dp else PageRadius
    return RoundedCornerShape(
        topStart = corner(Spine.Start, Spine.Top),
        topEnd = corner(Spine.End, Spine.Top),
        bottomEnd = corner(Spine.End, Spine.Bottom),
        bottomStart = corner(Spine.Start, Spine.Bottom),
    )
}

@Composable
private fun Modifier.spineShade(spine: Spine): Modifier {
    val shadow = Orime.sheet.shadow
    val fade = listOf(shadow.copy(alpha = 0.16f), shadow.copy(alpha = 0f))
    return drawBehind {
        val reach = SpineShade.toPx()
        val brush = when (spine) {
            Spine.None -> return@drawBehind
            Spine.Start -> Brush.horizontalGradient(fade, 0f, reach)
            Spine.End -> Brush.horizontalGradient(fade, size.width, size.width - reach)
            Spine.Top -> Brush.verticalGradient(fade, 0f, reach)
            Spine.Bottom -> Brush.verticalGradient(fade, size.height, size.height - reach)
        }
        drawRect(brush)
    }
}
