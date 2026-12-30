package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.core.reading.Speech
import io.github.dizag.magnifier.core.reading.SpeechEnd
import io.github.dizag.magnifier.core.text.ReadingLanguage

/**
 * One speech of [PhoneVoice]. What is said before [start] waits for it. [onOver] is called once, at once, even from
 * inside a function of this class.
 */
internal class PhoneSpeech(
    private val language: ReadingLanguage,
    private val newId: () -> String,
    private val onOver: (SpeechEnd) -> Unit,
) : Speech {
    private class Reader(val engine: TtsEngine, val voice: OfferedVoice)

    private var reader: Reader? = null
    private val early = mutableListOf<String>()

    /** The pieces given to the engine and not yet said. */
    private val unsaid = mutableSetOf<String>()
    private var isWhole = false
    private var isOver = false

    /**
     * The engine is ready. Its voices are asked for each time: the person may have just installed one. False when the
     * engine does not answer; the speech is then as before and can start on another.
     */
    fun start(engine: TtsEngine): Boolean {
        val voices = engine.voices() ?: return false
        val voice = VoiceChoice.best(voices, language)
        if (voice == null) finish(SpeechEnd.NO_VOICE) else startWith(Reader(engine, voice))
        return true
    }

    /** The engine is done with the piece [id], which may be of an earlier speech. */
    fun pieceDone(id: String, ok: Boolean) {
        if (!unsaid.remove(id)) return
        if (ok) finishIfAllIsSaid() else finish(SpeechEnd.FAILED)
    }

    fun finish(end: SpeechEnd) {
        if (isOver) return
        isOver = true
        onOver(end)
    }

    override fun say(text: String) {
        val ready = reader
        if (ready == null) early += text else speak(text, ready)
    }

    override fun end() {
        isWhole = true
        finishIfAllIsSaid()
    }

    override fun stop() {
        if (isOver) return
        reader?.engine?.stop()
        finish(SpeechEnd.STOPPED)
    }

    private fun startWith(ready: Reader) {
        reader = ready
        early.forEach { speak(it, ready) }
        finishIfAllIsSaid()
    }

    private fun speak(text: String, with: Reader) {
        for (piece in TextPieces.of(text, with.engine.longest)) {
            if (isOver) return
            val id = newId()
            if (with.engine.speak(piece, with.voice, id)) unsaid += id else finish(SpeechEnd.FAILED)
        }
    }

    private fun finishIfAllIsSaid() {
        if (isWhole && reader != null && unsaid.isEmpty()) finish(SpeechEnd.FINISHED)
    }
}
