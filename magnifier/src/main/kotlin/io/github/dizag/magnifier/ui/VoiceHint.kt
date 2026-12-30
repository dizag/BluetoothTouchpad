package io.github.dizag.magnifier.ui

import io.github.dizag.magnifier.R
import io.github.dizag.magnifier.core.reading.VoiceNote
import io.github.dizag.magnifier.core.text.ReadingLanguage

/** What to say in place of the sound, or null when there is nothing wrong with the voice for [language]. */
fun voiceHint(note: VoiceNote?, language: ReadingLanguage, canGetVoice: () -> Boolean): Notice? = when (note) {
    null -> null
    VoiceNote.MISSING ->
        Notice(listOf(Line(R.string.no_voice, language)), if (canGetVoice()) Offer.GET_VOICE else null)
    VoiceNote.NO_ENGINE -> noticeOf(R.string.no_speech_engine)
    VoiceNote.FAILED -> noticeOf(R.string.voice_failed)
}
