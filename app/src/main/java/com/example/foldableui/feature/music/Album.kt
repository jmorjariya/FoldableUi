package com.example.foldableui.feature.music

import androidx.compose.runtime.Immutable

@Immutable
data class Track(val title: String, val seconds: Int)

internal const val ALBUM = "Eight Folds"
internal const val BAND = "Low Tide Ensemble"

/** An album that does not exist, by a band that does not either. */
internal val eightFolds: List<Track> = listOf(
    Track("Valley Fold", 192),
    Track("Mountain Fold", 245),
    Track("Inside Reverse", 168),
    Track("Petal", 216),
    Track("Squash", 141),
    Track("Crimp", 238),
    Track("Open Sink", 310),
    Track("Crane", 284),
)
