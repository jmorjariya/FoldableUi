package com.example.foldableui.app

import androidx.lifecycle.ViewModel
import com.example.foldableui.day.Agenda
import com.example.foldableui.feature.reader.ReaderState

/** Holds the work people do in the app, so folding, rotating or recreating the activity never loses it. */
class OrimeViewModel : ViewModel() {
    val agenda = Agenda()
    val reader = ReaderState()
}
