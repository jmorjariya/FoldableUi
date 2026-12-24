package com.example.foldableui.feature.music

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

enum class Repeat(val label: String) { Off("Off"), Album("Whole album"), Track("This track") }

/** Going back this many seconds into a track starts it again instead of leaving it. */
private const val JUST_BEGUN = 3f

/** What is playing, how far it has got, and what comes after it. */
@Stable
class MusicState(
    val tracks: List<Track> = eightFolds,
    private val random: Random = Random.Default
) {

    var index by mutableIntStateOf(tracks.lastIndex)
        private set
    var position by mutableFloatStateOf(112f)
        private set
    var isPlaying by mutableStateOf(false)
    var repeat by mutableStateOf(Repeat.Off)
    var favourites by mutableStateOf(setOf(tracks.lastIndex))
        private set

    private var order by mutableStateOf(tracks.indices.toList())
    private var hasShuffledOrder by mutableStateOf(false)

    /** Shuffling keeps what is playing now and deals the other tracks out once each after it. */
    var isShuffled: Boolean
        get() = hasShuffledOrder
        set(value) {
            hasShuffledOrder = value
            order = if (value) dealtAfter(index) else tracks.indices.toList()
        }

    val track: Track get() = tracks[index]

    /** How far through the album this is, if one full turn is all of it. */
    val turn: Float get() = (index + position / track.seconds) / tracks.size

    fun play(index: Int) {
        pick(index)
        position = 0f
        isPlaying = true
    }

    fun next() = start(neighbour(1))

    fun previous() =
        start(if (position > JUST_BEGUN || index == order.first()) index else neighbour(-1))

    fun seek(share: Float) {
        position = (share * track.seconds).coerceIn(0f, track.seconds - 1f)
    }

    fun turnTo(turn: Float) {
        val at = turn.mod(1f) * tracks.size
        val track = at.toInt().coerceAtMost(tracks.lastIndex)
        if (track != index) pick(track)
        seek(at - index)
    }

    fun toggleFavourite() {
        favourites = if (index in favourites) favourites - index else favourites + index
    }

    /** Lets [seconds] of music go by, through as many tracks as that takes. */
    fun advance(seconds: Float) {
        var left = seconds
        while (position + left >= track.seconds) {
            left -= track.seconds - position
            finish()
            if (!isPlaying) return
        }
        position += left
    }

    /** Goes to a track somebody chose. When shuffled, all the others come after it once more. */
    private fun pick(index: Int) {
        this.index = index
        if (hasShuffledOrder) order = dealtAfter(index)
    }

    private fun dealtAfter(index: Int): List<Int> =
        listOf(index) + (tracks.indices - index).shuffled(random)

    private fun finish() {
        if (repeat == Repeat.Track) return start(index)
        val wasLast = index == order.last()
        next()
        if (wasLast && repeat == Repeat.Off) isPlaying = false
    }

    private fun start(index: Int) {
        this.index = index
        position = 0f
    }

    private fun neighbour(step: Int): Int = order[(order.indexOf(index) + step).mod(order.size)]
}
