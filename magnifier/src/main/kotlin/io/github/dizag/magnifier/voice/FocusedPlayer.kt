package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.TaskQueue

/**
 * Plays on [worker] while this app is the one that is heard. [focus] is taken for the first piece and kept until
 * [stop], so that music does not come back between two sentences. [report] gets the kind of a failure only.
 */
class FocusedPlayer(
    private val focus: AudioFocus,
    private val sink: SoundSink,
    private val worker: TaskQueue,
    private val main: TaskQueue,
    private val report: (String) -> Unit,
) : PcmPlayer {
    private enum class Hold { NONE, HELD, LOST }

    private class Piece(val samples: FloatArray, val onEnd: (PlayEnd) -> Unit) {
        /** The worker asks while main decides. */
        @Volatile
        var isWanted = true
    }

    private var hold = Hold.NONE
    private var current: Piece? = null

    override fun play(samples: FloatArray, onEnd: (PlayEnd) -> Unit) {
        val piece = Piece(samples, onEnd)
        current = piece
        if (hold == Hold.NONE && focus.take(::lost)) hold = Hold.HELD
        when (hold) {
            Hold.NONE -> main.post { over(piece, PlayEnd.FAILED) }
            Hold.HELD -> worker.post { sound(piece) }
            Hold.LOST -> main.post { over(piece, PlayEnd.INTERRUPTED) }
        }
    }

    override fun stop() {
        current?.isWanted = false
        current = null
        if (hold != Hold.NONE) focus.giveBack()
        hold = Hold.NONE
    }

    private fun lost() {
        hold = Hold.LOST
        current?.let { over(it, PlayEnd.INTERRUPTED) }
    }

    private fun sound(piece: Piece) {
        if (!piece.isWanted) return
        val end = try {
            sink.play(piece.samples) { piece.isWanted }
            PlayEnd.PLAYED
        } catch (e: Throwable) {
            report("Player failed: ${e.javaClass.simpleName}")
            PlayEnd.FAILED
        }
        main.post { over(piece, end) }
    }

    /** Only the first end of a piece counts, and none after [stop]. */
    private fun over(piece: Piece, end: PlayEnd) {
        if (current !== piece) return
        current = null
        piece.isWanted = false
        piece.onEnd(end)
    }
}
