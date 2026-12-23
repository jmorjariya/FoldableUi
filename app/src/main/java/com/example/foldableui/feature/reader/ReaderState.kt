package com.example.foldableui.feature.reader

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

private val textSizes = listOf(15, 17, 19, 22, 25)

/** Where somebody is in the book, how large they like the text and which corners they folded. */
@Stable
class ReaderState {
    var place by mutableStateOf(Place(chapter = 0, offset = 0))
        private set

    var marks by mutableStateOf(emptyList<Place>())
        private set

    private var step by mutableIntStateOf(1)

    /** In sp. */
    val textSize: Int get() = textSizes[step]
    val canEnlarge: Boolean get() = step < textSizes.lastIndex
    val canReduce: Boolean get() = step > 0

    fun open(place: Place) {
        this.place = place
    }

    fun enlarge() {
        if (canEnlarge) step++
    }

    fun reduce() {
        if (canReduce) step--
    }

    fun isMarked(page: BookPage): Boolean = marks.any { it in page }

    /** Folds the corner of [page], or smooths it out, along with any mark that text size moved onto it. */
    fun toggleMark(page: BookPage) {
        marks = if (isMarked(page)) {
            marks.filterNot { it in page }
        } else {
            (marks + page.place).sortedWith(compareBy(Place::chapter, Place::offset))
        }
    }
}
