package io.github.dizag.trackpad.speech

import io.github.dizag.trackpad.core.dictation.SAMPLE_RATE

/** A model in the assets: its [folder], how sherpa-onnx runs it and the [silence] it needs. */
enum class SpeechModel(
    val folder: String,
    val type: String,
    val decoding: String,
    val silence: SilenceAround,
) {
    // A very short piece can be too little for the model.
    BULGARIAN("speech", "transducer", "modified_beam_search", SilenceAround(shortest = HALF_SECOND)),

    /** English and French. Without silence before it, a word that starts at once is lost. */
    LATIN(
        "speech-latin", "nemo_transducer", "greedy_search",
        SilenceAround(before = HALF_SECOND, after = HALF_SECOND),
    ),
}

private const val HALF_SECOND = SAMPLE_RATE / 2
