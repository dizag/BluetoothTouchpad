package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class LatestSoundTest {
    private var wanted = true
    private var asked = 0
    private var wakes = 0
    private var now = 0L
    private val sound = LatestSound({ asked++; wanted }, { wakes++ }, { now })

    private fun open() = sound.opened()!!

    /** The newest piece of the recording in progress. */
    private fun take() = sound.take(sound.recorded!!)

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

        assertContentEquals(shortArrayOf(2), take())
        assertEquals(1, asked)
    }

    @Test
    fun theNewestSoundWins() {
        val feed = open()
        feed.hear(1, 2)
        feed.hear(3, 4)

        assertContentEquals(shortArrayOf(3, 4), take())
    }

    @Test
    fun aPieceIsTakenOnce() {
        open().hear(1)

        take()

        assertNull(take())
    }

    @Test
    fun theSoundIsCopied() {
        val buffer = shortArrayOf(1, 2, 3)
        open().heard(buffer, 2)

        buffer.fill(9)

        assertContentEquals(shortArrayOf(1, 2), take())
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
        assertNull(take())

        b.hear(2)
        a.hear(3)

        assertContentEquals(shortArrayOf(2), take())
    }

    @Test
    fun theSoundOfAnotherRecordingIsNotTakenForAnEarlierOne() {
        open()
        val first = sound.recorded!!
        open().hear(1)

        assertNull(sound.take(first))

        assertContentEquals(shortArrayOf(1), take())
    }

    @Test
    fun aRecordingIsOneObjectFromItsStartToItsEnd() {
        assertNull(sound.recorded)

        val feed = open()
        val recorded = assertNotNull(sound.recorded)
        now = 2_000_000_000
        feed.hear(1)
        assertSame(recorded, sound.recorded)
        assertEquals(2f, recorded.seconds)

        feed.closed()
        assertNull(sound.recorded)
    }

    @Test
    fun aLateCloseKeepsTheRecordedOfTheNewRecording() {
        val a = open()
        val first = sound.recorded
        open()
        val second = sound.recorded
        assertNotSame(first, second)

        a.closed()

        assertSame(second, sound.recorded)
    }

    @Test
    fun noSoundIsLeftAfterTheRecording() {
        val feed = open()
        val recorded = sound.recorded!!
        feed.hear(1)

        feed.closed()

        assertNull(sound.take(recorded))
    }

    @Test
    fun clearDropsTheRecordingForGood() {
        val feed = open()
        val recorded = sound.recorded!!
        feed.hear(1)

        sound.clear()
        feed.hear(2)

        assertFalse(sound.recording)
        assertNull(sound.recorded)
        assertNull(sound.take(recorded))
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
