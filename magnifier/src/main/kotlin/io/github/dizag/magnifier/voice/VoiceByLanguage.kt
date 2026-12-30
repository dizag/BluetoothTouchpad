package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.core.reading.Speaker
import io.github.dizag.magnifier.core.reading.Speech
import io.github.dizag.magnifier.core.reading.SpeechEnd
import io.github.dizag.magnifier.core.text.ReadingLanguage

/** Bulgarian has a voice of its own; [others] reads the rest. */
class VoiceByLanguage(private val bulgarian: Speaker, private val others: Speaker) : Speaker {
    override fun begin(language: ReadingLanguage, onEnd: (SpeechEnd) -> Unit): Speech =
        speakerOf(language).begin(language, onEnd)

    private fun speakerOf(language: ReadingLanguage): Speaker = when (language) {
        ReadingLanguage.BULGARIAN -> bulgarian
        ReadingLanguage.ENGLISH, ReadingLanguage.FRENCH -> others
    }
}
