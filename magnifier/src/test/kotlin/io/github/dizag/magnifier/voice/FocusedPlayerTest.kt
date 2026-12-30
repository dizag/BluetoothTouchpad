package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.ManualQueue
import io.github.dizag.magnifier.voice.PlayEnd.FAILED
import io.github.dizag.magnifier.voice.PlayEnd.INTERRUPTED
import io.github.dizag.magnifier.voice.PlayEnd.PLAYED
import kotlin.test.Test
import kotlin.test.assertEquals

class FocusedPlayerTest {
    private val worker = ManualQueue()
    private val main = ManualQueue()
    private val focus = FakeFocus()
    private val sink = FakeSink()
    private val reports = mutableListOf<String>()
    private val player = FocusedPlayer(focus, sink, worker, main) { reports += it }
    private val ends = mutableListOf<PlayEnd>()

    private fun play(sound: Float) = player.play(floatArrayOf(sound)) { ends += it }

    private fun runAll() {
        worker.runAll()
        main.runAll()
    }

    @Test
    fun aPieceIsPlayedOnTheWorkerAndToldOnMain() {
        play(1f)
        assertEquals(emptyList(), sink.played)
        worker.runAll()
        assertEquals(listOf(1f), sink.played)
        assertEquals(emptyList(), ends)
        main.runAll()
        assertEquals(listOf(PLAYED), ends)
    }

    @Test
    fun theFocusIsKeptBetweenThePiecesUntilStop() {
        play(1f)
        runAll()
        play(2f)
        runAll()
        assertEquals(listOf("take"), focus.calls)
        player.stop()
        player.stop()
        assertEquals(listOf("take", "giveBack"), focus.calls)
        play(3f)
        runAll()
        assertEquals(listOf("take", "giveBack", "take"), focus.calls)
        assertEquals(listOf(1f, 2f, 3f), sink.played)
    }

    @Test
    fun nothingIsPlayedWithoutTheFocus() {
        focus.isGiven = false
        play(1f)
        assertEquals(emptyList(), ends) // not from inside play
        runAll()
        assertEquals(emptyList(), sink.played)
        assertEquals(listOf(FAILED), ends)
        player.stop()
        assertEquals(listOf("take"), focus.calls) // there is nothing to give back
    }

    @Test
    fun stopEndsThePieceWithoutNews() {
        sink.whilePlaying = { player.stop() }
        play(1f)
        runAll()
        assertEquals(listOf(false), sink.wantedAfter)
        assertEquals(emptyList(), ends)
    }

    @Test
    fun aPieceStoppedBeforeItsTurnIsNotPlayed() {
        play(1f)
        player.stop()
        play(2f)
        runAll()
        assertEquals(listOf(2f), sink.played)
        assertEquals(listOf(PLAYED), ends)
    }

    @Test
    fun theLostFocusInterruptsThePiece() {
        sink.whilePlaying = { focus.lose() }
        play(1f)
        runAll()
        assertEquals(listOf(false), sink.wantedAfter)
        assertEquals(listOf(INTERRUPTED), ends)
    }

    @Test
    fun theFocusLostBetweenTwoPiecesInterruptsTheNext() {
        play(1f)
        runAll()
        focus.lose()
        play(2f)
        assertEquals(listOf(PLAYED), ends) // not from inside play
        runAll()
        assertEquals(listOf(1f), sink.played)
        assertEquals(listOf(PLAYED, INTERRUPTED), ends)
        player.stop()
        play(3f)
        runAll()
        assertEquals(listOf(1f, 3f), sink.played) // a new speech asks again
    }

    @Test
    fun aSinkThatCannotPlayIsAFailureOfWhichOnlyTheKindIsReported() {
        sink.whilePlaying = { error("Сол.") }
        play(1f)
        runAll()
        assertEquals(listOf(FAILED), ends)
        assertEquals(listOf("Player failed: IllegalStateException"), reports)
    }
}
