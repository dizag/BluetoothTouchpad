package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.typing.SpokenLanguage

/** Samples a second in every recording: what the microphone gives and the models take. */
const val SAMPLE_RATE = 16_000

/** A recording stops by itself after this long. */
const val LONGEST_RECORDING_MS = 60_000L

/** The microphone. */
interface Recorder {
    /**
     * Starts recording. [onReady] says the microphone hears, [onError] that it cannot; after
     * [onError] there is nothing to [stop]. Both are called on the core thread.
     */
    fun start(onReady: () -> Unit, onError: () -> Unit)

    /** What was recorded: [SAMPLE_RATE], mono, -1..1. */
    fun stop(): FloatArray
}

/** Hears that a recording starts, before the microphone does. */
fun interface RecordingListener {
    fun onRecording()
}

/** What became of a recording. */
sealed interface Recognition {
    /** The words, "" for nothing. */
    data class Text(val text: String) : Recognition

    /** There is no speech model to hear with. */
    data object NoModel : Recognition
}

/** Speech to text. */
interface SpeechRecognizer {
    /** [onResult] is called on the core thread, in the order of the calls to [recognize]. */
    fun recognize(samples: FloatArray, spoken: SpokenLanguage, onResult: (Recognition) -> Unit)
}

/** The field that says how the dictation goes. */
interface StatusSink {
    fun show(note: DictationNote)
}
