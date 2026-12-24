package com.example.foldableui.feature.reader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.width
import com.example.foldableui.R
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.theme.BookFamily
import kotlin.math.abs
import kotlin.math.sign

internal const val CHAPTERS = 7
private val TitleHeight = 168.dp

/** The title of a chapter never takes more than this share of its first page. */
private const val MOST_TITLE = 0.46f
private val FlickSpeed = 500.dp

/** Taps on this share of a single page, from the left, go back. */
private const val BACK_ZONE = 0.3f

/** A book whose spine is the crease of the device: pages turn around it, whichever way it runs. */
@Composable
fun ReaderScreen(state: ReaderState, onBack: () -> Unit) {
    val frame = bookFrame(LocalFold.current)
    val titleHeight = titleHeight(frame)
    val book = rememberTypesetBook(frame, titleHeight, state.textSize)
    val opening = book.openingAt(state.place)
    val turn = rememberPageTurn(state, book, opening)
    var isContentsOpen by rememberSaveable { mutableStateOf(false) }
    BackHandler(isContentsOpen) { isContentsOpen = false }

    Box(Modifier.fillMaxSize()) {
        ReaderControls(
            state,
            book,
            opening,
            frame,
            onBack,
            onContents = { isContentsOpen = !isContentsOpen })
        Box(Modifier
            .at(frame.whole)
            .turnsPages(turn, frame))
        OpenBook(book, opening, turn, frame) { page, isSecond ->
            PagePaper(
                page = page,
                book = book,
                frame = frame,
                titleHeight = titleHeight,
                spine = frame.spineOf(isSecond),
                isMarked = page != null && state.isMarked(page),
                onMark = { page?.let(state::toggleMark) },
            ) { customActions = turn.actions() }
        }
        ContentsSheet(isContentsOpen, book, state, frame.second ?: frame.first) { place ->
            state.open(place)
            isContentsOpen = false
        }
    }
}

@Composable
private fun titleHeight(frame: BookFrame): Dp =
    (TitleHeight * LocalDensity.current.fontScale).coerceAtMost(frame.column.height * MOST_TITLE)

@Composable
private fun rememberTypesetBook(frame: BookFrame, titleHeight: Dp, textSize: Int): TypesetBook {
    val resources = LocalResources.current
    val chapters = remember(resources) {
        parseBook(
            resources.openRawResource(R.raw.book_of_tea).bufferedReader().use { it.readText() })
    }
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    return remember(chapters, frame, titleHeight, textSize, density, measurer) {
        val style = TextStyle(
            fontFamily = BookFamily,
            fontSize = textSize.sp,
            lineHeight = 1.55.em,
            lineBreak = LineBreak.Paragraph,
        )
        with(density) {
            val area = TextArea(frame.column.height.toPx(), titleHeight.toPx())
            val width = Constraints.fixedWidth(frame.column.width.roundToPx())
            TypesetBook(chapters, if (frame.second == null) 1 else 2, area) {
                measurer.measure(
                    it,
                    style,
                    constraints = width
                )
            }
        }
    }
}

@Composable
private fun rememberPageTurn(state: ReaderState, book: TypesetBook, opening: Opening): PageTurn {
    val scope = rememberCoroutineScope()
    // The turn outlives this book: larger text or an unfolded device sets it anew, on other pages.
    val next by rememberUpdatedState { direction: Int ->
        book.turned(opening, direction)?.firstPlace(book)
    }
    return remember(state) {
        PageTurn(scope, canTurn = { next(it) != null }, onTurned = { next(it)?.let(state::open) })
    }
}

private fun Opening.firstPlace(book: TypesetBook): Place =
    book.pages(this).first()?.place ?: Place(chapter, offset = 0)

private fun PageTurn.actions() = listOf(
    CustomAccessibilityAction("Next page") { turn(1); true },
    CustomAccessibilityAction("Previous page") { turn(-1); true },
)

/** The spine lies wherever the two pages meet; a single page has none. */
private fun BookFrame.spineOf(isSecond: Boolean): Spine = when {
    second == null -> Spine.None
    isUpright -> if (isSecond) Spine.Start else Spine.End
    else -> if (isSecond) Spine.Top else Spine.Bottom
}

/** Drag a page and it follows the finger; tap one side of the book to go that way. */
@Composable
private fun Modifier.turnsPages(turn: PageTurn, frame: BookFrame): Modifier {
    val density = LocalDensity.current
    val pages = if (frame.second == null) 1 else 2
    val reach =
        with(density) { (if (frame.isUpright) frame.first.width else frame.first.height).toPx() } * pages
    val flickSpeed = with(density) { FlickSpeed.toPx() }
    val drag = rememberDraggableState { turn.drag(by = -it / reach) }
    return draggable(
        state = drag,
        orientation = if (frame.isUpright) Orientation.Horizontal else Orientation.Vertical,
        onDragStopped = { velocity -> turn.letGo(flick = if (abs(velocity) > flickSpeed) -velocity.sign.toInt() else 0) },
    ).pointerInput(turn, frame) {
        detectTapGestures { tap ->
            val goesBack = when {
                frame.second == null -> tap.x < size.width * BACK_ZONE
                frame.isUpright -> tap.x < frame.first.width.toPx()
                else -> tap.y < frame.first.height.toPx()
            }
            turn.turn(if (goesBack) -1 else 1)
        }
    }
}
