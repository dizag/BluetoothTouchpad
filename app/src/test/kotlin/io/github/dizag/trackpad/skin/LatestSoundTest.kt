package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LatestSoundTest {
    private var wanted = true
    private var asked = 0
    private var wakes = 0
    private val sound = LatestSound({ asked++; wanted }, { wakes++ })

    private fun open() = sound.opened()!!

    private fun SoundFeed.hear(vararg samples: Short) = heard(samples, samples.size)

    @Test
    fun soundIsHeardOnlyWhenWanted() {
        wanted = false

        assertNull(sound.opened())

        assertFalse(sound.recording)
        assertEquals(0, wakes)
    }

    @Test
    fun itIsAskedOnceForARecording() {
        val feed = open()
        wanted = false
        feed.hear(1)
        feed.hear(2)

        assertContentEquals(shortArrayOf(2), sound.take())
        assertEquals(1, asked)
    }

    @Test
    fun theNewestSoundWins() {
        val feed = open()
        feed.hear(1, 2)
        feed.hear(3, 4)

        assertContentEquals(shortArrayOf(3, 4), sound.take())
    }

    @Test
    fun aPieceIsTakenOnce() {
        open().hear(1)

        sound.take()

        assertNull(sound.take())
    }

    @Test
    fun theSoundIsCopied() {
        val buffer = shortArrayOf(1, 2, 3)
        open().heard(buffer, 2)

        buffer.fill(9)

        assertContentEquals(shortArrayOf(1, 2), sound.take())
    }

    @Test
    fun aLateCloseDoesNotEndTheNewRecording() {
        val a = open()
        val b = open()
        a.closed()
        assertTrue(sound.recording)

        b.closed()
        assertFalse(sound.recording)
    }

    @Test
    fun anOldRecordingIsNotHeard() {
        val a = open()
        a.hear(1)
        val b = open()
        assertNull(sound.take())

        b.hear(2)
        a.hear(3)

        assertContentEquals(shortArrayOf(2), sound.take())
    }

    @Test
    fun noSoundIsLeftAfterTheRecording() {
        val feed = open()
        feed.hear(1)

        feed.closed()

        assertNull(sound.take())
    }

    @Test
    fun clearDropsTheRecordingForGood() {
        val feed = open()
        feed.hear(1)

        sound.clear()
        feed.hear(2)

        assertFalse(sound.recording)
        assertNull(sound.take())
    }

    @Test
    fun everyChangeWakes() {
        val feed = open()
        assertEquals(1, wakes)

        feed.hear(1)
        assertEquals(2, wakes)

        feed.closed()
        assertEquals(3, wakes)
    }
}
