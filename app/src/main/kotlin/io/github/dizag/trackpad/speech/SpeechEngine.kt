package io.github.dizag.trackpad.speech

/** A loaded model. It takes its time and is used from one thread. */
fun interface SpeechEngine {
    /** The words in [samples] (16 kHz, mono, -1..1), "" for none. */
    fun transcribe(samples: FloatArray): String
}
