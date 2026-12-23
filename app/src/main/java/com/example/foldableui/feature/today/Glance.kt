package com.example.foldableui.feature.today

import androidx.compose.runtime.Immutable

/** What the tiles on Today say. Each value belongs to the screen its tile opens. */
@Immutable
data class Glance(
    val temperature: Int,
    val sky: String,
    val dish: String,
    val dinner: String,
    val track: String,
    val isPlaying: Boolean,
    val leftToday: Int,
    val budget: Int,
    val unread: Int,
    val newestLetter: String,
    val artist: String = "Low Tide Ensemble",
    val steps: Int = 14_208,
    val stepGoal: Int = 12_000,
    val lampsOn: Int = 3,
    val roomTemperature: Int = 21,
)
