package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.core.reading.Speaker
import io.github.dizag.magnifier.core.reading.Speech
import io.github.dizag.magnifier.core.reading.SpeechEnd
import io.github.dizag.magnifier.core.text.ReadingLanguage
import io.github.dizag.magnifier.core.text.ReadingLanguage.BULGARIAN
import io.github.dizag.magnifier.core.text.ReadingLanguage.ENGLISH
import io.github.dizag.magnifier.core.text.ReadingLanguage.FRENCH
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class VoiceByLanguageTest {
    /** Keeps the languages asked for, and ends each speech at once. */
    private class OneSpeech : Speaker, Speech {
        val languages = mutableListOf<ReadingLanguage>()

        override fun begin(language: ReadingLanguage, onEnd: (SpeechEnd) -> Unit): Speech {
            languages += language
            onEnd(SpeechEnd.FINISHED)
            return this
        }

        override fun say(text: String) = Unit
        override fun end() = Unit
        override fun stop() = Unit
    }

    @Test
    fun onlyBulgarianGoesToTheFirst() {
        val bulgarian = OneSpeech()
        val others = OneSpeech()
        val voice = VoiceByLanguage(bulgarian, others)
        var ends = 0

        assertSame<Speech>(bulgarian, voice.begin(BULGARIAN) { ends++ })
        assertSame<Speech>(others, voice.begin(ENGLISH) { ends++ })
        assertSame<Speech>(others, voice.begin(FRENCH) { ends++ })

        assertEquals(listOf(BULGARIAN), bulgarian.languages)
        assertEquals(listOf(ENGLISH, FRENCH), others.languages)
        assertEquals(3, ends)
    }
}
