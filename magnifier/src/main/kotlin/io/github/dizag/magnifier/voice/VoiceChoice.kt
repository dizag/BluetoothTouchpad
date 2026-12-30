package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.core.text.ReadingLanguage

/**
 * Which voice of the phone reads a language. The magnifier works offline, so only a voice that is on the phone will do.
 */
object VoiceChoice {
    /** The name decides between equals, so that the voice is the same each time. */
    private val bestFirst = compareByDescending<OfferedVoice> { it.quality }.thenBy { it.name }

    fun best(voices: List<OfferedVoice>, language: ReadingLanguage): OfferedVoice? =
        voices.filter { it.installed && !it.needsNetwork && it.language in codesOf(language) }.minWithOrNull(bestFirst)

    /** Some engines name the language by two letters, others by three. */
    private fun codesOf(language: ReadingLanguage): Set<String> = when (language) {
        ReadingLanguage.BULGARIAN -> setOf("bg", "bul")
        ReadingLanguage.ENGLISH -> setOf("en", "eng")
        ReadingLanguage.FRENCH -> setOf("fr", "fra", "fre")
    }
}
