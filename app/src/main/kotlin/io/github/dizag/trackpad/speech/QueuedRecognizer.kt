package io.github.dizag.trackpad.speech

import io.github.dizag.shared.Answer
import io.github.dizag.shared.LoadedOnce
import io.github.dizag.shared.TaskQueue
import io.github.dizag.shared.attempt
import io.github.dizag.trackpad.core.dictation.Recognition

/**
 * Loads the engine once on [worker], when it is first needed or [prepare]d, and gives it the
 * recordings there one by one. Each gets one answer on [core], "" when there is nothing or the
 * recognition failed. [report] gets the failures, never the words or the sound.
 */
class QueuedRecognizer(
    load: () -> SpeechEngine,
    worker: TaskQueue,
    core: TaskQueue,
    private val report: (String) -> Unit,
    private val quiet: QuietCheck = QuietCheck(),
) : ModelRecognizer {
    private val engine = LoadedOnce(load, worker, core, "Speech model", report)

    /** Loads the engine before anything is said. */
    fun prepare() = engine.prepare()

    override fun recognize(samples: FloatArray, onResult: (Recognition) -> Unit) =
        engine.ask({ textOf(samples, it) }) { onResult(recognitionOf(it)) }

    private fun recognitionOf(answer: Answer<String>): Recognition = when (answer) {
        is Answer.Ready -> Recognition.Text(answer.value)
        Answer.NotLoaded -> Recognition.NoModel
        // Required of a `when`, though not expected: [textOf] catches its own failures.
        Answer.Failed -> Recognition.Text("")
    }

    /** A failure is caught here, to be reported as one of the recognition and not of the model. */
    private fun textOf(samples: FloatArray, engine: SpeechEngine): String =
        attempt("Speech recognition failed", report) {
            if (quiet.isTooQuiet(samples)) "" else engine.transcribe(samples)
        }.orEmpty()
}
