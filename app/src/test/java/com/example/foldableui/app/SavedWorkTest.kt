package com.example.foldableui.app

import android.os.Parcel
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.testing.viewModelScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.day.Day
import com.example.foldableui.day.EventKind
import com.example.foldableui.feature.kirigami.Cut
import com.example.foldableui.feature.kirigami.KirigamiState
import com.example.foldableui.feature.mail.MailFilter
import com.example.foldableui.feature.reader.BookPage
import com.example.foldableui.feature.reader.Place
import com.example.foldableui.ui.components.PendingAction
import com.example.foldableui.ui.theme.Sheet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Recreating the scenario does what Android does to an app it closed in the background: only what was saved comes back. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SavedWorkTest {

    @Test
    fun `a day nobody has touched looks the same afterwards`() = afterKill({}) { before ->
        assertEquals(before.agenda.events, agenda.events)
        assertEquals(before.mail.letters, mail.letters)
        assertEquals(before.glance, glance)
        assertEquals(before.kirigami.design, kirigami.design)
        assertNull(calendar.draft)
        assertNull(mail.opened)
    }

    @Test
    fun `an added event is still planned`() = afterKill({
        calendar.select(Day.date.plusDays(3))
        calendar.startAdding()
        calendar.change { copy(kind = EventKind.Market) }
        calendar.name.setTextAndPlaceCursorAtEnd("Flea market")
        calendar.add()
    }) { before ->
        assertEquals(before.agenda.events, agenda.events)
        assertEquals("Flea market", agenda.on(Day.date.plusDays(3)).single().title)
        assertEquals(Day.date.plusDays(3), calendar.selected)
        assertNull(calendar.draft)
    }

    @Test
    fun `an event that is being written can be finished`() = afterKill({
        calendar.turn(1)
        calendar.startAdding()
        calendar.change { startingAt(600).lasting(90).copy(kind = EventKind.Call) }
        calendar.name.setTextAndPlaceCursorAtEnd("Call Leif")
    }) { before ->
        assertEquals(before.calendar.draft, calendar.draft)
        assertEquals("Call Leif", calendar.name.text.toString())
        assertEquals(before.calendar.month, calendar.month)
    }

    @Test
    fun `an event that was just added is not offered again`() = runTest {
        orime().use { scenario ->
            val calendar = scenario.viewModel.calendar
            calendar.startAdding()
            val adding = launch { calendar.add() }
            advanceTimeBy(PendingAction.WORK_MILLIS + 1)

            scenario.recreate()

            assertNull(scenario.viewModel.calendar.draft)
            assertEquals(1, scenario.viewModel.agenda.events.count { it.place == "Added by you" })
            adding.cancel()
        }
    }

    @Test
    fun `an event that was still being added is planned all the same`() = runTest {
        orime().use { scenario ->
            val calendar = scenario.viewModel.calendar
            calendar.startAdding()
            calendar.name.setTextAndPlaceCursorAtEnd("Flea market")
            val adding = launch { calendar.add() }
            advanceTimeBy(1)

            scenario.recreate()

            assertNull(scenario.viewModel.calendar.draft)
            assertEquals(1, scenario.viewModel.agenda.events.count { it.title == "Flea market" })
            adding.cancel()
        }
    }

    @Test
    fun `letters stay read, starred, answered and archived`() = afterKill({
        mail.markRead("etsuko-today")
        mail.toggleStar("mum-plants")
        mail.toggleStar("halden-proofs")
        mail.reply("kenji-boiler", "It was not me")
        mail.archive("ticket-tokyo")
    }) { before ->
        assertEquals(before.mail.letters, mail.letters)
        assertFalse(mail.letters.any { it.id == "ticket-tokyo" })
        assertNull("there is nothing left to undo", mail.lastArchived)
    }

    @Test
    fun `a reply that was being written is still there`() = afterKill({
        mail.open("leif-tonight")
        mail.replyTo("leif-tonight").draft.setTextAndPlaceCursorAtEnd("Bring sake")
    }) {
        assertEquals("leif-tonight", mail.opened?.id)
        assertEquals("Bring sake", mail.replyTo("leif-tonight").draft.text.toString())
    }

    @Test
    fun `a letter that was read under a filter stays in the list`() = afterKill({
        mail.choose(MailFilter.Unread)
        mail.open("etsuko-today")
    }) { before ->
        assertEquals(MailFilter.Unread, mail.filter)
        assertEquals(before.mail.shown, mail.shown)
    }

    @Test
    fun `the book is open at the same place, with its marks and letter size`() = afterKill({
        reader.open(Place(chapter = 3, offset = 1200))
        reader.toggleMark(page(chapter = 1, start = 40))
        reader.toggleMark(page(chapter = 2, start = 900))
        reader.enlarge()
    }) { before ->
        assertEquals(before.reader.place, reader.place)
        assertEquals(before.reader.marks, reader.marks)
        assertEquals(before.reader.textSize, reader.textSize)
    }

    @Test
    fun `cuts come back, and so do undo and redo`() = afterKill({
        kirigami.newSheet()
        kirigami.cut(stroke(0))
        kirigami.cut(stroke(1))
        kirigami.fold(6)
        kirigami.undo()
        kirigami.pullOpen(0.4f)
        kirigami.sheet = Sheet.Teal
    }) { before ->
        assertEquals(before.kirigami.design, kirigami.design)
        assertEquals(0.4f, kirigami.open)
        assertEquals(Sheet.Teal, kirigami.sheet)
        listOf(before, this).forEach { it.kirigami.redo() }
        assertEquals(before.kirigami.design, kirigami.design)
        listOf(before, this).forEach { model -> repeat(3) { model.kirigami.undo() } }
        assertEquals(before.kirigami.design, kirigami.design)
        assertTrue(kirigami.canUndo)
    }

    @Test
    fun `only the last twenty steps can be undone afterwards`() = afterKill({
        repeat(30) { kirigami.cut(stroke(it)) }
    }) {
        val undone = generateSequence { kirigami.takeIf { it.canUndo }?.undo() }.count()

        assertEquals(20, undone)
    }

    @Test
    fun `only the next twenty steps can be redone afterwards`() = afterKill({
        repeat(30) { kirigami.cut(stroke(it)) }
        repeat(30) { kirigami.undo() }
    }) {
        val redone = generateSequence { kirigami.takeIf { it.canRedo }?.redo() }.count()

        assertEquals(20, redone)
    }

    @Test
    fun `a sheet full of cuts stays far below what Android can save`() {
        val kirigami = KirigamiState()
        repeat(100) { kirigami.cut(stroke(it)) }

        val saved = with(KirigamiState.Saver) { SaverScope { true }.save(kirigami) }
        val parcel = Parcel.obtain().apply { writeBundle(saved) }

        assertTrue("${parcel.dataSize()} bytes", parcel.dataSize() < 256 * 1024)
        parcel.recycle()
    }

    @Test
    fun `cooking goes on where it was`() = afterKill({
        kitchen.servings = 5
        kitchen.showsIngredients = true
        kitchen.gather(kitchen.recipe.ingredients[1])
        kitchen.gather(kitchen.recipe.ingredients[4])
        kitchen.goTo(2)
        kitchen.addMinute()
    }) { before ->
        assertEquals(5, kitchen.servings)
        assertTrue(kitchen.showsIngredients)
        assertEquals(before.kitchen.gathered, kitchen.gathered)
        assertEquals(2, kitchen.index)
        assertEquals(before.kitchen.remaining, kitchen.remaining)
        assertEquals(before.kitchen.share, kitchen.share)
    }

    @Test
    fun `dinner that is served stays on the table`() = afterKill({
        repeat(kitchen.recipe.steps.size) { kitchen.next() }
    }) {
        assertTrue(kitchen.isServed)
    }

    @Test
    fun `the kitchen timer also counts the time the app was gone`() = afterKill({
        kitchen.startOrPause()
        kitchenClock.tick(5 * SECOND)
        kitchenClock.tick(6 * SECOND)
    }) { before ->
        assertTrue(kitchen.isRunning)
        kitchenClock.tick(96 * SECOND)

        assertEquals(before.kitchen.remaining - 90f, kitchen.remaining, 0.01f)
    }

    private fun afterKill(
        work: suspend OrimeViewModel.() -> Unit,
        check: OrimeViewModel.(before: OrimeViewModel) -> Unit,
    ) = runTest {
        orime().use { scenario ->
            val before = scenario.viewModel
            before.work()
            scenario.recreate()
            scenario.viewModel.check(before)
        }
    }
}

private const val SECOND = 1_000_000_000L
private const val CORNERS = 200

private fun orime() = viewModelScenario { OrimeViewModel(createSavedStateHandle()) }

/** As many corners as a finger leaves on its way around a large piece of paper. */
private fun stroke(number: Int) = Cut(List(CORNERS) { Offset(number + it / CORNERS.toFloat(), it.toFloat()) })

private fun page(chapter: Int, start: Int) = BookPage(chapter, number = 0, lines = 0..0, start, end = start + 500)
