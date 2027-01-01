package com.example.foldableui.app

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.example.foldableui.day.Agenda
import com.example.foldableui.feature.atlas.AtlasState
import com.example.foldableui.feature.calendar.CalendarState
import com.example.foldableui.feature.kirigami.KirigamiState
import com.example.foldableui.feature.kitchen.KitchenState
import com.example.foldableui.feature.mail.MailState
import com.example.foldableui.feature.move.Measure
import com.example.foldableui.feature.move.MoveState
import com.example.foldableui.feature.music.BAND
import com.example.foldableui.feature.music.MusicState
import com.example.foldableui.feature.reader.ReaderState
import com.example.foldableui.feature.rooms.RoomsState
import com.example.foldableui.feature.today.Glance
import com.example.foldableui.feature.wallet.WalletState
import com.example.foldableui.feature.weather.WeatherState
import com.example.foldableui.feature.weather.weekAhead

/**
 * Holds the work people do in the app, so folding, rotating or recreating the activity never loses it.
 * What takes effort to do again is also [saved], for when Android closes the app in the background.
 */
@OptIn(SavedStateHandleSaveableApi::class)
class OrimeViewModel(saved: SavedStateHandle) : ViewModel() {
    val agenda = saved.saveable("agenda", saver = Agenda.Saver) { Agenda() }
    val calendar =
        saved.saveable("calendar", saver = CalendarState.saver(agenda)) { CalendarState(agenda) }
    val reader = saved.saveable("reader", saver = ReaderState.Saver) { ReaderState() }
    val mail = saved.saveable("mail", saver = MailState.Saver) { MailState() }
    val music = MusicState()
    val wallet = WalletState()
    val weather = WeatherState()
    val kitchen = saved.saveable("kitchen", saver = KitchenState.Saver) { KitchenState() }
    val rooms = RoomsState()
    val atlas = AtlasState()
    val kirigami = saved.saveable("kirigami", saver = KirigamiState.Saver) { KirigamiState() }
    val move = MoveState()

    internal val musicClock = RunningClock(music::advance)
    internal val kitchenClock =
        saved.saveable("kitchenClock", saver = RunningClock.saver(kitchen::advance)) {
            RunningClock(kitchen::advance)
        }
    internal val walkClock = RunningClock(move::advance)

    /** What the tiles on Today say. Every value comes from the screen that its tile opens. */
    val glance: Glance
        get() = Glance(
            temperature = weather.now,
            sky = "${weekAhead.first().sky.label} all day",
            lamps = rooms.lamps,
            warmth = rooms.warmth,
            dish = kitchen.recipe.name,
            dinner = kitchen.progress,
            track = music.track.title,
            artist = BAND,
            isPlaying = music.isPlaying,
            leftToday = wallet.leftToday,
            budget = wallet.dailyBudget,
            unread = mail.unread,
            newestLetter = mail.newest?.let { "${it.from.name}: ${it.subject}" }
                ?: "The letter box is empty",
            steps = move.count(Measure.Steps),
            stepsNote = move.remark(Measure.Steps),
        )
}
