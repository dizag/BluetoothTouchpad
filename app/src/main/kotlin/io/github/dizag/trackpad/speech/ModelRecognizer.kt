package io.github.dizag.trackpad.speech

import io.github.dizag.trackpad.core.dictation.Recognition

/** Recognition by one model, whatever languages it knows. */
fun interface ModelRecognizer {
    fun recognize(samples: FloatArray, onResult: (Recognition) -> Unit)
}
