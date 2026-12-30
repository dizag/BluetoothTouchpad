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
    private val speeches = OneSpeech<PhoneSpeech>(main)

    /** The engine was already reopened for the speech of now. */
    private var isReopened = false

    /** Never used twice, so late news of an old piece is not taken for a new one. */
    private var pieces = 0

    override fun begin(language: ReadingLanguage, onEnd: (SpeechEnd) -> Unit): Speech {
        val speech = speeches.begin(onEnd) { onOver ->
            PhoneSpeech(language, { "${pieces++}" }) {
                if (it == SpeechEnd.NO_VOICE || it == SpeechEnd.FAILED) closeEngine()
                onOver(it)
            }
        }
        isReopened = false
        start(speech)
        return speech
    }

    override fun close() {
        isClosed = true
        speeches.stop()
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
            { id, ok -> main.post { speeches.current?.pieceDone(id, ok) } },
        )
    }

    private fun opened(ready: TtsEngine?) {
        isOpening = false
        engine = ready
        when {
            isClosed -> closeEngine()
            ready == null -> speeches.current?.finish(if (isReopened) SpeechEnd.FAILED else SpeechEnd.NO_ENGINE)
            else -> speeches.current?.let { startOn(ready, it) }
        }
    }

    private fun closeEngine() {
        engine?.close()
        engine = null
    }
}
