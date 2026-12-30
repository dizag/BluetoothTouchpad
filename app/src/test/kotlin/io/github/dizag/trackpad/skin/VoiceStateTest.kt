package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VoiceStateTest {
    private var now = 0L

    /** Happens once, when the clock is next asked. */
    private var meanwhile = {}
    private val sound = LatestSound({ true }, {}, {
        meanwhile.also { meanwhile = {} }()
        now
    })
    private val state = VoiceState(sound, SkinConfig())

    private val loud = ShortArray(PIECE) { 10_000 }
    private val silent = ShortArray(PIECE)

    private fun open() = sound.opened()!!

    private fun SoundFeed.hear(piece: ShortArray) = heard(piece, piece.size)

    private fun pass(ms: Long) {
        now += ms * 1_000_000
    }

    /** A second of pieces like [piece], with a step after each. */
    private fun SoundFeed.speak(piece: ShortArray) = repeat(50) {
        hear(piece)
        state.step(FRAME)
        pass(ms = 20)
    }

    private fun assertEmpty() = assertTrue(state.trace.heights.all { it == 0f })

    @Test
    fun eachSecondShowsWhatWasHeardInIt() {
        val feed = open()
        feed.speak(loud)
        feed.speak(silent)
        feed.speak(loud)

        assertEquals(listOf(1f, 0f, 1f, 0f), state.trace.heights.take(4))
        assertEquals(1f, state.bands.level, 0.001f)
    }

    @Test
    fun afterTheRecordingTheRingsStayAsTheyWere() {
        val feed = open()
        feed.speak(loud)
        state.step(FRAME)
        val seconds = state.seconds
        val heights = state.trace.heights.toList()

        feed.closed()
        pass(ms = 500)
        repeat(60) { state.step(FRAME) }

        assertEquals(1f, seconds)
        assertEquals(seconds, state.seconds)
        assertEquals(heights, state.trace.heights.toList())
        assertEquals(0f, state.bands.level)
    }

    @Test
    fun aNewRecordingStartsEmptyAndFromZero() {
        val first = open()
        first.speak(loud)
        first.closed()
        state.step(FRAME)

        open()
        state.step(FRAME)

        assertEquals(0f, state.seconds)
        assertEmpty()
    }

    @Test
    fun aNewRecordingBetweenTwoStepsStartsEmptyAndFromZero() {
        val first = open()
        first.speak(loud)
        first.hear(loud)
        first.closed()

        val second = open()
        pass(ms = 100)
        state.step(FRAME)

        assertEquals(0.1f, state.seconds)
        assertEmpty()

        // Too short to tell how loud it is, so the loudness heard last would stand for it.
        second.hear(ShortArray(1))
        repeat(60) { state.step(FRAME) }
        assertEmpty()
    }

    @Test
    fun aRecordingThatStartsDuringAStepIsNotMixedWithTheLast() {
        open()
        pass(ms = 5_000)
        meanwhile = { open().hear(loud) }

        state.step(FRAME)
        assertEquals(5f, state.seconds)
        assertEmpty()

        repeat(60) { state.step(FRAME) }
        assertEquals(0f, state.seconds)
        assertEquals(listOf(1f, 0f), state.trace.heights.take(2))
    }

    @Test
    fun theTimeIsTheClocksAndNotTheFrames() {
        open()
        state.step(0.05f)
        pass(ms = 3_000)
        state.step(0.05f)

        assertEquals(3f, state.seconds)
    }

    @Test
    fun aRecordingPastTheLastSecondKeepsTheRingFull() {
        val feed = open()
        pass(ms = 60_000)
        feed.speak(loud)

        assertEquals(1f, state.trace.heights.last())
    }

    @Test
    fun theRingsTurnWhileSomethingRecordsAndLoudSoundTurnsThemBack() {
        state.step(FRAME)
        assertEquals(0f, state.turn.turned)

        val feed = open()
        feed.speak(silent)
        val turned = state.turn.turned
        assertTrue(turned > 0f)

        feed.speak(loud)
        assertTrue(state.turn.turned < turned)

        feed.closed()
        repeat(120) { state.step(FRAME) }
        val stopped = state.turn.turned
        state.step(FRAME)
        assertEquals(stopped, state.turn.turned, 1e-5f)
    }
}
