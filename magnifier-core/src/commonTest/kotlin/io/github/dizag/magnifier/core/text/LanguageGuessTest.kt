package io.github.dizag.magnifier.core.text

import io.github.dizag.magnifier.core.text.ReadingLanguage.BULGARIAN
import io.github.dizag.magnifier.core.text.ReadingLanguage.ENGLISH
import io.github.dizag.magnifier.core.text.ReadingLanguage.FRENCH
import kotlin.test.Test
import kotlin.test.assertEquals

class LanguageGuessTest {
    private fun of(text: String) = LanguageGuess.of(text)

    @Test
    fun mostlyCyrillicIsBulgarian() {
        assertEquals(BULGARIAN, of("Приемайте Aspirin след хранене"))
    }

    @Test
    fun frenchIsKnownByAccentsAndShortWords() {
        assertEquals(FRENCH, of("Prendre un comprimé après le repas"))
        assertEquals(FRENCH, of("Une fois par jour"))
    }

    @Test
    fun englishIsTheAnswerWhenUnsure() {
        assertEquals(ENGLISH, of("Take one tablet"))
        assertEquals(ENGLISH, of("500"))
        assertEquals(ENGLISH, of("Take the tablet at the café"))
    }
}
