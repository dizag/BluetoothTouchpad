package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.core.text.ReadingLanguage.BULGARIAN
import io.github.dizag.magnifier.core.text.ReadingLanguage.ENGLISH
import io.github.dizag.magnifier.core.text.ReadingLanguage.FRENCH
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VoiceChoiceTest {
    private val plain = offered("plain", quality = 300)

    @Test
    fun aVoiceThatNeedsTheNetworkIsNeverChosen() {
        val online = offered("online", quality = 500, needsNetwork = true)
        assertEquals(plain, VoiceChoice.best(listOf(plain, online), ENGLISH))
        assertNull(VoiceChoice.best(listOf(online), ENGLISH))
    }

    @Test
    fun aVoiceThatIsNotInstalledIsNeverChosen() {
        val absent = offered("absent", quality = 500, installed = false)
        assertEquals(plain, VoiceChoice.best(listOf(plain, absent), ENGLISH))
        assertNull(VoiceChoice.best(listOf(absent), ENGLISH))
    }

    @Test
    fun theBestQualityWins() {
        val better = offered("z-better", quality = 400)
        assertEquals(better, VoiceChoice.best(listOf(plain, better, offered("a-worse", quality = 100)), ENGLISH))
    }

    @Test
    fun theNameDecidesBetweenEquals() {
        val voices = listOf(offered("b"), offered("a"), offered("c"))
        assertEquals("a", VoiceChoice.best(voices, ENGLISH)?.name)
        assertEquals("a", VoiceChoice.best(voices.reversed(), ENGLISH)?.name)
    }

    @Test
    fun onlyAVoiceOfTheLanguageIsChosen() {
        val french = offered("french", language = "fr")
        assertEquals(plain, VoiceChoice.best(listOf(plain, french), ENGLISH))
        assertEquals(french, VoiceChoice.best(listOf(french, plain), FRENCH))
        assertNull(VoiceChoice.best(listOf(french, plain), BULGARIAN))
    }

    @Test
    fun codesOfThreeLettersAreKnownToo() {
        for ((code, language) in listOf("eng" to ENGLISH, "fra" to FRENCH, "bul" to BULGARIAN)) {
            val voices = listOf(offered("voice", language = code), offered("other", language = "de"))
            assertEquals("voice", VoiceChoice.best(voices, language)?.name)
        }
    }
}
