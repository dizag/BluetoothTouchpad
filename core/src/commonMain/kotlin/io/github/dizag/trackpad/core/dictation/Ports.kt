package io.github.dizag.trackpad.core.dictation

/** The microphone. */
interface Recorder {
    /**
     * Starts recording. [onReady] says the microphone hears, [onError] that it cannot; after
     * [onError] there is nothing to [stop]. Both are called on the core thread.
     */
    fun start(onReady: () -> Unit, onError: () -> Unit)

    /** What was recorded: 16 kHz, mono, -1..1. */
    fun stop(): FloatArray
}

/** Speech to text. */
interface SpeechRecognizer {
    /**
     * [onText] gets the words, "" for nothing. It is called on the core thread, in the order of
     * the calls to [recognize].
     */
    fun recognize(samples: FloatArray, onText: (String) -> Unit)
}

/** The one-line field that says how the dictation goes. */
interface StatusSink {
    fun show(text: String)
}
