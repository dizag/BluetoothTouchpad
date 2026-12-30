package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.core.voice.SentenceVoice
import io.github.dizag.magnifier.core.voice.SpeechPiece

/** Every sentence is a piece. The sound of a piece is its text, by letter. */
class FakeSentences : SentenceVoice {
    /** Neither this text nor this piece can be made. */
    var bad: String? = null
    val asked = mutableListOf<String>()
    val made = mutableListOf<String>()

    override fun pieces(text: String): List<SpeechPiece> {
        asked += text
        check(text != bad)
        val sentences = text.split(Regex("(?<=[.!?]) ")).filter { sentence -> sentence.any(Char::isLetter) }
        return sentences.map { SpeechPiece(it, 0f) }
    }

    override fun sound(piece: SpeechPiece): FloatArray {
        check(piece.text != bad)
        made += piece.text
        return FloatArray(piece.text.length) { piece.text[it].code.toFloat() }
    }
}

/** Remembers what it is given as text; the test decides when and how each piece ends. */
class FakePlayer : PcmPlayer {
    private var onEnd: ((PlayEnd) -> Unit)? = null
    val played = mutableListOf<String>()
    var stops = 0
        private set

    override fun play(samples: FloatArray, onEnd: (PlayEnd) -> Unit) {
        check(this.onEnd == null) { "Two pieces at once" }
        this.onEnd = onEnd
        played += samples.joinToString("") { "${it.toInt().toChar()}" }
    }

    override fun stop() {
        stops++
        onEnd = null
    }

    /** Nothing when the player was stopped. */
    fun answer(end: PlayEnd) {
        val waiting = onEnd
        onEnd = null
        waiting?.invoke(end)
    }
}

class FakeFocus : AudioFocus {
    private var onLost: (() -> Unit)? = null
    var isGiven = true
    val calls = mutableListOf<String>()

    override fun take(onLost: () -> Unit): Boolean {
        calls += "take"
        this.onLost = onLost.takeIf { isGiven }
        return isGiven
    }

    override fun giveBack() {
        calls += "giveBack"
        onLost = null
    }

    fun lose() = onLost?.invoke()
}

class FakeSink : SoundSink {
    /** What happens on the phone in the middle of a piece. */
    var whilePlaying: () -> Unit = {}
    val played = mutableListOf<Float>()

    /** For each piece, whether it was still wanted after [whilePlaying]. */
    val wantedAfter = mutableListOf<Boolean>()

    override fun play(samples: FloatArray, isWanted: () -> Boolean) {
        played += samples.single()
        whilePlaying()
        wantedAfter += isWanted()
    }
}
