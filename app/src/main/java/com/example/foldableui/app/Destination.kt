package com.example.foldableui.app

import com.example.foldableui.ui.paper.Figures
import com.example.foldableui.ui.paper.PaperFigure
import com.example.foldableui.ui.theme.Sheet

/**
 * Every screen, with the origami figure and the sheet of paper that stand for it.
 * Apart from the first two they are listed by hue, so the pack fans out like a spectrum.
 */
enum class Destination(
    val title: String,
    val blurb: String,
    val figure: PaperFigure,
    val sheet: Sheet,
    /** Takes the whole window and hides the dock. */
    val isImmersive: Boolean = false,
    /** Lies on the neutral desk instead of its own tinted ground. */
    val isOnDesk: Boolean = false,
    /** Lies with the coloured side of its paper up. */
    val isColourSideUp: Boolean = false,
) {
    Welcome(
        "Welcome",
        "Fold the paper to begin.",
        Figures.Crane,
        Sheet.Vermilion,
        isImmersive = true
    ),
    Pack(
        "Pack",
        "Twelve sheets, one for each part of the day.",
        Figures.Square,
        Sheet.Vermilion,
        isOnDesk = true
    ),

    Today(
        "Today",
        "Where to be next, and what the day still holds.",
        Figures.Crane,
        Sheet.Vermilion,
        isOnDesk = true
    ),
    Calendar(
        "Calendar",
        "November at a glance, and each day in detail.",
        Figures.FortuneTeller,
        Sheet.Persimmon
    ),
    Rooms("Rooms", "Every lamp and heater in the house.", Figures.House, Sheet.Marigold),
    Kitchen("Kitchen", "Miso-glazed aubergine, one step at a time.", Figures.Bowl, Sheet.Matcha),
    Wallet("Wallet", "What was spent, and what is left for today.", Figures.Koi, Sheet.Pine),
    Atlas("Atlas", "The walk from gate to temple on a folded map.", Figures.Boat, Sheet.Teal),
    Weather("Weather", "The sky over Kyoto, hour by hour.", Figures.Sun, Sheet.Cerulean),
    Mail("Mail", "Letters from the people you meet this week.", Figures.Plane, Sheet.Cobalt),
    Reader(
        "Reader",
        "The Book of Tea, page by page.",
        Figures.Book,
        Sheet.Indigo,
        isImmersive = true
    ),
    Kirigami(
        "Kirigami",
        "Fold, cut, and open it to see what you made.",
        Figures.Butterfly,
        Sheet.Violet
    ),
    Music(
        "Music",
        "One album in eight folds.",
        Figures.Pinwheel,
        Sheet.Plum,
        isColourSideUp = true
    ),
    Move("Move", "Steps, stairs and the climb to the summit.", Figures.Fox, Sheet.Azalea);

    companion object {
        /** The twelve sheets dealt out by the pack. */
        val packed: List<Destination> = entries - setOf(Welcome, Pack)

        /** Always one tap away, in dock order. */
        val docked: List<Destination> = listOf(Today, Calendar, Pack, Mail, Music)
    }
}
