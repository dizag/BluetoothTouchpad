package io.github.dizag.trackpad.speech

import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.core.dictation.Recognition

/**
 * Loads the engine once on [worker], when it is first needed or [prepare]d, and gives it the
 * recordings there one by one. Each gets one answer on [core], "" when there is nothing or the recognition failed. [report] gets the failures,
 * never the words or the sound.
 */
class QueuedRecognizer(
    private val load: () -> SpeechEngine,
    private val worker: TaskQueue,
    private val core: TaskQueue,
    private val report: (String) -> Unit,
    private val quiet: QuietCheck = QuietCheck(),
) : ModelRecognizer {
    /** Only the worker touches it. */
    private val engine by lazy(LazyThreadSafetyMode.NONE) { attempt("Speech model not loaded", load) }

    /** Loads the engine before anything is said. */
    fun prepare() = worker.post { engine }

    override fun recognize(samples: FloatArray, onResult: (Recognition) -> Unit) = worker.post {
        val result = engine?.let { Recognition.Text(textOf(samples, it)) } ?: Recognition.NoModel
        core.post { onResult(result) }
    }

    private fun textOf(samples: FloatArray, engine: SpeechEngine): String =
        attempt("Speech recognition failed") {
            if (quiet.isTooQuiet(samples)) "" else engine.transcribe(samples)
        }.orEmpty()

    /** Errors too: a missing native library or too little memory must not leave a request open. */
    private fun <T> attempt(failure: String, block: () -> T): T? = try {
        block()
    } catch (e: Throwable) {
        report("$failure: ${e.javaClass.simpleName}")
        null
    }
}
