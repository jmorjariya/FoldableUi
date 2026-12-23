package com.example.foldableui.feature.music

import com.example.foldableui.day.asClock
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicStateTest {

    private val music = MusicState(random = Random(7))
    private val last = music.tracks.lastIndex

    @Test
    fun `a track that ends hands over to the next one`() {
        music.play(2)

        music.advance(music.track.seconds.toFloat())

        assertEquals(3, music.index)
        assertEquals(0f, music.position)
        assertTrue(music.isPlaying)
    }

    @Test
    fun `the album stops after its last track, ready to start again`() {
        music.play(last)

        music.advance(music.track.seconds.toFloat())

        assertFalse(music.isPlaying)
        assertEquals(0, music.index)
        assertEquals(0f, music.position)
    }

    @Test
    fun `repeating the album goes on from the last track to the first`() {
        music.repeat = Repeat.Album
        music.play(last)

        music.advance(music.track.seconds.toFloat())

        assertTrue(music.isPlaying)
        assertEquals(0, music.index)
    }

    @Test
    fun `repeating a track plays it again`() {
        music.repeat = Repeat.Track
        music.play(4)

        music.advance(music.track.seconds.toFloat())

        assertTrue(music.isPlaying)
        assertEquals(4, music.index)
        assertEquals(0f, music.position)
    }

    @Test
    fun `back restarts a track, or goes to the one before if it has only just begun`() {
        music.play(3)
        music.advance(30f)

        music.previous()
        assertEquals(3 to 0f, music.index to music.position)

        music.previous()
        assertEquals(2, music.index)
    }

    @Test
    fun `seeking never leaves the track`() {
        music.play(1)

        music.seek(1f)
        assertEquals(1, music.index)
        assertTrue(music.position < music.track.seconds)

        music.seek(-0.5f)
        assertEquals(0f, music.position)
    }

    @Test
    fun `one full turn of the wheel is the whole album`() {
        music.turnTo(0f)
        assertEquals(0 to 0f, music.index to music.position)

        music.turnTo(3.5f / 8)
        assertEquals(3, music.index)
        assertEquals(music.track.seconds / 2f, music.position, 0.5f)
        assertEquals(3.5f / 8, music.turn, 0.001f)

        // Turned past the end, it carries on from the start.
        music.turnTo(1.125f)
        assertEquals(1, music.index)
    }

    @Test
    fun `shuffling plays every track once before any comes round again`() {
        music.play(5)
        music.isShuffled = true

        val played = List(music.tracks.size) { music.index.also { music.next() } }

        assertEquals(5, played.first())
        assertEquals(music.tracks.indices.toSet(), played.toSet())
        assertFalse(played == played.sorted())
    }

    @Test
    fun `times are written in minutes and seconds`() {
        assertEquals(listOf("0:00", "0:07", "3:12", "10:00"), listOf(0, 7, 192, 600).map { it.asClock() })
    }

    @Test
    fun `a track picked while shuffling is followed by all the others`() {
        music.play(5)
        music.isShuffled = true
        val lastInOrder = List(music.tracks.size) { music.index.also { music.next() } }.last()

        music.play(lastInOrder)
        val played = music.tracks.indices.mapNotNull {
            music.index.takeIf { music.isPlaying }.also { music.advance(music.track.seconds.toFloat()) }
        }

        assertEquals(lastInOrder, played.first())
        assertEquals(music.tracks.indices.toSet(), played.toSet())
    }

    @Test
    fun `the album plays on through all the time the app was away`() {
        music.play(0)

        music.advance(music.tracks[0].seconds + music.tracks[1].seconds + 10f)

        assertEquals(2, music.index)
        assertEquals(10f, music.position, 0.01f)
        assertTrue(music.isPlaying)
    }

    @Test
    fun `however long the app was away, the album stops after its last track`() {
        music.play(0)

        music.advance(24 * 60 * 60f)

        assertFalse(music.isPlaying)
        assertEquals(0 to 0f, music.index to music.position)
    }
}
