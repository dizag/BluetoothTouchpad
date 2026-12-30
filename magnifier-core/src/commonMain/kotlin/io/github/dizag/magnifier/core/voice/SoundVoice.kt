package io.github.dizag.magnifier.core.voice

/** Turns the words into sounds, written in the signs of the voice model. */
internal class SoundVoice(data: VoiceData) : WordVoice {
    private val normalizer = BulgarianNormalizer(data)
    private val latinWords = LatinWords(data.latinWords)
    private val numberStress = data.numberStress

    fun soundsOf(text: String): String = spokenText(normalizer.normalize(text), this)

    override fun bulgarian(word: MarkedWord, following: String?): String {
        val small = word.letters.lowercase()
        val vowels = small.count { it.isVowel() }
        val stress = word.stress ?: numberStress[small]?.takeIf { vowels > 1 && it in 0 until vowels }
        return wordSounds(small, stress, following)
    }

    /** Latin words are first written in Bulgarian and then read as any other text. */
    override fun latin(words: List<String>): String =
        soundsOf(words.joinToString(" ", transform = latinWords::inBulgarian))
}
