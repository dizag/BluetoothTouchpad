package io.github.dizag.trackpad.speech

import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.core.dictation.SpeechRecognizer

/**
 * Loads the engine once on [worker] and gives it the recordings there one by one. Each gets one
 * answer on [core], "" when there is nothing or something failed. [report] gets the failures,
 * never the words or the sound.
 */
class QueuedRecognizer(
    load: () -> SpeechEngine,
    private val worker: TaskQueue,
    private val core: TaskQueue,
    private val report: (String) -> Unit,
    private val quiet: QuietCheck = QuietCheck(),
) : SpeechRecognizer {
    /** Only the worker touches it. */
    private var engine: SpeechEngine? = null

    init {
        worker.post { engine = attempt("Speech model not loaded", load) }
    }

    override fun recognize(samples: FloatArray, onText: (String) -> Unit) = worker.post {
        val text = attempt("Speech recognition failed") {
            if (quiet.isTooQuiet(samples)) "" else engine?.transcribe(samples)
        }.orEmpty()
        core.post { onText(text) }
    }

    /** Errors too: a missing native library or too little memory must not leave a request open. */
    private fun <T> attempt(failure: String, block: () -> T): T? = try {
        block()
    } catch (e: Throwable) {
        report("$failure: ${e.javaClass.simpleName}")
        null
    }
}
