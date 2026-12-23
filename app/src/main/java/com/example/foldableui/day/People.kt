package com.example.foldableui.day

import androidx.compose.runtime.Immutable
import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.PaperFigure
import com.example.foldableui.ui.theme.Sheet

/** Somebody Noor hears from. The figure and its paper stand in for a photograph. */
@Immutable
data class Person(val name: String, val figure: PaperFigure, val sheet: Sheet)

object People {
    val Etsuko = Person("Etsuko Mori", Figures.Butterfly, Sheet.Violet)
    val Leif = Person("Leif Aasen", Figures.Fox, Sheet.Persimmon)
    val Kenji = Person("Kenji Ueda", Figures.House, Sheet.Marigold)
    val Mum = Person("Mum", Figures.MapleLeaf, Sheet.Vermilion)
    val Halden = Person("Studio Halden", Figures.Pinwheel, Sheet.Plum)
    val Kurotani = Person("Kurotani paper village", Figures.Crane, Sheet.Matcha)
    val TicketOffice = Person("Ticket office", Figures.Boat, Sheet.Teal)
}
