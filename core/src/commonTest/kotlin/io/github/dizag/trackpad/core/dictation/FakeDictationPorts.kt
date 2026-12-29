package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.Haptics
import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.typing.SpokenLanguage

/** A microphone the test drives: [ready] and [fail] answer the latest start. */
class FakeRecorder : Recorder {
    var starts = 0
    var stops = 0
    var samples = floatArrayOf(0.5f)
    private val readies = mutableListOf<() -> Unit>()
    private val errors = mutableListOf<() -> Unit>()

    override fun start(onReady: () -> Unit, onError: () -> Unit) {
        starts++
        readies += onReady
        errors += onError
    }

    override fun stop(): FloatArray {
        stops++
        return samples
    }

    fun ready(start: Int = starts) = readies[start - 1]()

    fun fail(start: Int = starts) = errors[start - 1]()
}

/** Keeps every request; the test answers them by number, the first being 0. */
class FakeRecognizer : SpeechRecognizer {
    val heard = mutableListOf<FloatArray>()
    val languages = mutableListOf<SpokenLanguage>()
    private val answers = mutableListOf<(Recognition) -> Unit>()

    /** When set, a request is answered before [recognize] returns. */
    var atOnce: String? = null

    override fun recognize(samples: FloatArray, spoken: SpokenLanguage, onResult: (Recognition) -> Unit) {
        heard += samples
        languages += spoken
        answers += onResult
        atOnce?.let { onResult(Recognition.Text(it)) }
    }

    fun answer(text: String, request: Int = answers.lastIndex) = answers[request](Recognition.Text(text))

    fun noModel(request: Int = answers.lastIndex) = answers[request](Recognition.NoModel)
}

class FakeStatus : StatusSink {
    val shown = mutableListOf<DictationNote>()

    /** The last note; a dictated text as itself, which is easier to compare. */
    val field: Any? get() = shown.lastOrNull().let { if (it is DictationNote.Text) it.text else it }

    override fun show(note: DictationNote) {
        shown += note
    }
}

class FakeHaptics : Haptics {
    val played = mutableListOf<Buzz>()

    override fun play(b: Buzz) {
        played += b
    }
}

/** With [atOnce] a batch is over before submit returns, otherwise when [finish] says. */
class FakeKeyOut : KeyOut {
    var atOnce = true
    val batches = mutableListOf<List<KeyStep>>()
    private val pending = ArrayDeque<(Boolean) -> Unit>()

    override fun submit(
        batch: List<KeyStep>,
        onSent: (steps: Int) -> Unit,
        onDone: (completed: Boolean) -> Unit,
    ) {
        batches += batch
        if (atOnce) onDone(true) else pending += onDone
    }

    fun finish(completed: Boolean = true) = pending.removeFirst()(completed)
}
