package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.TaskQueue
import io.github.dizag.magnifier.core.reading.Speaker
import io.github.dizag.magnifier.core.reading.Speech
import io.github.dizag.magnifier.core.reading.SpeechEnd
import io.github.dizag.magnifier.core.text.ReadingLanguage

/**
 * The voices of the phone, one speech at a time: a new one stops the one before it. All calls come on the thread of
 * [main]. [open] starts an engine on the first need and may answer on any thread: with the engine, or null when it does
 * not start, and then with each piece that is done. An engine that let a speech down is replaced at the next one, as
 * it may have died, or the person may have changed it.
 */
class PhoneVoice(
    private val open: (onReady: (TtsEngine?) -> Unit, onDone: (id: String, ok: Boolean) -> Unit) -> Unit,
    private val main: TaskQueue,
) : Speaker, AutoCloseable {
    private var engine: TtsEngine? = null
    private var isOpening = false
    private var isClosed = false
    private var speech: PhoneSpeech? = null

    /** Never used twice, so late news of an old piece is not taken for a new one. */
    private var pieces = 0

    override fun begin(language: ReadingLanguage, onEnd: (SpeechEnd) -> Unit): Speech {
        speech?.stop()
        return PhoneSpeech(language, { "${pieces++}" }) { over(it, onEnd) }.also {
            speech = it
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
            ready != null -> next.start(ready)
            !isOpening -> openEngine()
        }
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
            ready == null -> speech?.finish(SpeechEnd.NO_ENGINE)
            else -> speech?.start(ready)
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
