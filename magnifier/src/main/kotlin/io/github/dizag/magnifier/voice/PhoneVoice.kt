package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.TaskQueue
import io.github.dizag.magnifier.core.reading.Speaker
import io.github.dizag.magnifier.core.reading.Speech
import io.github.dizag.magnifier.core.reading.SpeechEnd
import io.github.dizag.magnifier.core.text.ReadingLanguage

/**
 * The voices of the phone, one speech at a time: a new one stops the one before it. All calls come on the thread of
 * [main]. [open] starts an engine on the first need and may answer on any thread: with the engine, or null when it does
 * not start, and then with each piece that is done. An engine that does not answer is reopened once for the same
 * speech. One that let a speech down is replaced at the next, as it may have died, or the person may have changed it.
 */
class PhoneVoice(
    private val open: (onReady: (TtsEngine?) -> Unit, onDone: (id: String, ok: Boolean) -> Unit) -> Unit,
    private val main: TaskQueue,
) : Speaker, AutoCloseable {
    private var engine: TtsEngine? = null
    private var isOpening = false
    private var isClosed = false
    private var speech: PhoneSpeech? = null

    /** The engine was already reopened for this [speech]. */
    private var isReopened = false

    /** Never used twice, so late news of an old piece is not taken for a new one. */
    private var pieces = 0

    override fun begin(language: ReadingLanguage, onEnd: (SpeechEnd) -> Unit): Speech {
        speech?.stop()
        return PhoneSpeech(language, { "${pieces++}" }) { over(it, onEnd) }.also {
            speech = it
            isReopened = false
            start(it)
        }
    }

    override fun close() {
        isClosed = true
        speech?.stop()
        closeEngine()
    }

    private fun start(next: PhoneSpeech) {
        val ready = engine
        when {
            isClosed -> next.finish(SpeechEnd.NO_ENGINE)
            ready != null -> startOn(ready, next)
            !isOpening -> openEngine()
        }
    }

    private fun startOn(ready: TtsEngine, next: PhoneSpeech) {
        if (next.start(ready)) return
        closeEngine()
        if (isReopened) return next.finish(SpeechEnd.FAILED)
        isReopened = true
        openEngine()
    }

    private fun openEngine() {
        isOpening = true
        open(
            { ready -> main.post { opened(ready) } },
            { id, ok -> main.post { speech?.pieceDone(id, ok) } },
        )
    }

    private fun opened(ready: TtsEngine?) {
        isOpening = false
        engine = ready
        when {
            isClosed -> closeEngine()
            ready == null -> speech?.finish(if (isReopened) SpeechEnd.FAILED else SpeechEnd.NO_ENGINE)
            else -> speech?.let { startOn(ready, it) }
        }
    }

    private fun closeEngine() {
        engine?.close()
        engine = null
    }

    /** The news comes later, as [Speaker] promises. */
    private fun over(end: SpeechEnd, onEnd: (SpeechEnd) -> Unit) {
        speech = null
        if (end == SpeechEnd.NO_VOICE || end == SpeechEnd.FAILED) closeEngine()
        main.post { onEnd(end) }
    }
}
