package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.Answer
import io.github.dizag.magnifier.LoadedOnce
import io.github.dizag.magnifier.core.reading.SpeechEnd
import io.github.dizag.magnifier.core.voice.SentenceVoice
import io.github.dizag.magnifier.core.voice.SpeechPiece

/**
 * One speech of [BulgarianVoice]. While a piece is heard the next one is made, and no more than that, so that little is
 * done in vain when the speech is stopped. What cannot be made is left out: the rest is still worth hearing, and the
 * speech then ends with FAILED, as something is missing.
 */
internal class BulgarianSpeech(
    private val voice: LoadedOnce<SentenceVoice>,
    private val player: PcmPlayer,
    onOver: (SpeechEnd) -> Unit,
) : EndingSpeech(onOver) {
    private val lines = ArrayDeque<String>()
    private val pieces = ArrayDeque<SpeechPiece>()

    /** The sound that waits for the one before it. */
    private var made: FloatArray? = null
    private var isMaking = false
    private var isPlaying = false
    private var isSomethingMissing = false

    override val isAllSaid: Boolean
        get() = lines.isEmpty() && pieces.isEmpty() && made == null && !isMaking && !isPlaying

    override val lastEnd: SpeechEnd get() = if (isSomethingMissing) SpeechEnd.FAILED else SpeechEnd.FINISHED

    /** Each paragraph is a line of its own: a heading without a mark does not run into what follows it. */
    override fun say(text: String) {
        text.lineSequence().filterTo(lines) { it.isNotBlank() }
        advance()
    }

    private fun advance() {
        if (isOver) return
        if (!isPlaying) made?.let(::play)
        if (!isMaking && made == null) makeNext()
        finishIfAllIsSaid()
    }

    private fun play(sound: FloatArray) {
        made = null
        isPlaying = true
        player.play(sound) {
            isPlaying = false
            when (it) {
                PlayEnd.PLAYED -> advance()
                PlayEnd.INTERRUPTED -> finish(SpeechEnd.STOPPED)
                PlayEnd.FAILED -> finish(SpeechEnd.FAILED)
            }
        }
    }

    private fun makeNext() {
        val piece = pieces.removeFirstOrNull()
        if (piece != null) return make({ it.sound(piece) }) { made = it }
        val line = lines.removeFirstOrNull() ?: return
        make({ it.pieces(line) }) { pieces += it }
    }

    private fun <R : Any> make(use: (SentenceVoice) -> R, keep: (R) -> Unit) {
        isMaking = true
        voice.ask(use) {
            isMaking = false
            when (it) {
                is Answer.Ready -> keep(it.value)
                Answer.Failed -> isSomethingMissing = true
                Answer.NotLoaded -> finish(SpeechEnd.FAILED)
            }
            advance()
        }
    }
}
