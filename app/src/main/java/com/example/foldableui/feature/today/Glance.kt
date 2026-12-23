package com.example.foldableui.feature.today

import androidx.compose.runtime.Immutable

/** What the tiles on Today say. Each value belongs to the screen its tile opens. */
@Immutable
data class Glance(
    val temperature: Int = 15,
    val sky: String = "Clear all day",
    val track: String = "Crane",
    val artist: String = "Low Tide Ensemble",
    val isPlaying: Boolean = false,
    val unread: Int = 2,
    val newestLetter: String = "Etsuko: something for this afternoon",
    val leftToday: Int = 4_470,
    val budget: Int = 9_000,
    val steps: Int = 14_208,
    val stepGoal: Int = 12_000,
    val lampsOn: Int = 3,
    val roomTemperature: Int = 21,
)
