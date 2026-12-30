package io.github.dizag.magnifier.ui

import io.github.dizag.magnifier.R
import io.github.dizag.magnifier.core.reading.VoiceNote
import io.github.dizag.magnifier.core.text.ReadingLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VoiceHintTest {
    private fun hint(note: VoiceNote?, canGetVoice: Boolean = true) =
        voiceHint(note, ReadingLanguage.FRENCH) { canGetVoice }

    @Test
    fun aMissingVoiceIsNamedAndOffered() {
        val line = Line(R.string.no_voice, ReadingLanguage.FRENCH)
        assertEquals(Notice(listOf(line), Offer.GET_VOICE), hint(VoiceNote.MISSING))
    }

    @Test
    fun withNoScreenToOpenThereIsOnlyTheText() {
        val line = Line(R.string.no_voice, ReadingLanguage.FRENCH)
        assertEquals(Notice(listOf(line)), hint(VoiceNote.MISSING, canGetVoice = false))
    }

    @Test
    fun withoutASpeechEngineNothingIsOffered() {
        assertEquals(Notice(listOf(Line(R.string.no_speech_engine))), hint(VoiceNote.NO_ENGINE))
    }

    @Test
    fun aVoiceThatLeftSomethingOutIsTold() {
        assertEquals(Notice(listOf(Line(R.string.voice_failed))), hint(VoiceNote.FAILED))
    }

    @Test
    fun aVoiceThatIsWellNeedsNoHint() {
        assertNull(hint(null))
    }
}
