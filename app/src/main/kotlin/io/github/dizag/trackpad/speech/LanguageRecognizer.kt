package io.github.dizag.trackpad.speech

import io.github.dizag.trackpad.core.dictation.Recognition
import io.github.dizag.trackpad.core.dictation.SpeechRecognizer
import io.github.dizag.trackpad.core.typing.SpokenLanguage

/** Gives every recording to the model of the language it was spoken in. */
class LanguageRecognizer(private val modelOf: (SpokenLanguage) -> ModelRecognizer) : SpeechRecognizer {
    override fun recognize(samples: FloatArray, spoken: SpokenLanguage, onResult: (Recognition) -> Unit) =
        modelOf(spoken).recognize(samples, onResult)
}
