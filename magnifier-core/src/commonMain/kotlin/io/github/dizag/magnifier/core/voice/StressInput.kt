package io.github.dizag.magnifier.core.voice

/** A text between the two halves of the work: the stress model is asked, and its answers are put in the text. */
interface StressText {
    /** What to ask for each sentence, or null for a sentence in which nothing is unknown. */
    val batches: List<StressBatch?>

    /** @param choices for each of [batches] the vowel chosen for each word, or null if the model was not asked */
    fun apply(choices: List<IntArray?>): String
}

private val sentenceEnd = Regex("(?<=[.!?…]) ")

/** Finds the words of a text for which only the stress model can tell the stressed vowel. */
class StressInput(data: VoiceData) {
    private val normalizer = BulgarianNormalizer(data)
    private val tokenizer = StressTokenizer(data.stressPieces)
    private val numberStress = data.numberStress

    /** @throws IllegalArgumentException when there is a number that is too large to be said */
    fun prepare(text: String): StressText {
        val normalized = normalizer.normalize(LoneText.read(text) ?: text.trim { it.isSpace() })
        val written = composed(spokenText(normalized, WrittenVoice))
        val sentences = withChoicesApart(written).split(sentenceEnd)
        return PreparedText(sentences.map { StressSentence(it, tokenizer, numberStress) })
    }
}

private class PreparedText(private val sentences: List<StressSentence>) : StressText {
    override val batches: List<StressBatch?> = sentences.map { it.question }

    override fun apply(choices: List<IntArray?>): String =
        sentences.zip(choices) { sentence, chosen -> sentence.marked(chosen) }.joinToString(" ")
}

private class StressSentence(text: String, tokenizer: StressTokenizer, private val numberStress: Map<String, Int>) {
    private val words = stressWords(text)
    private val plain = text.filterNot { it.isStressMark() }

    val question: StressBatch? =
        if (words.any { known(it) == null }) stressQuestion(plain, words, tokenizer) else null

    fun marked(chosen: IntArray?): String = buildString {
        var from = 0
        words.forEachIndexed { number, word ->
            val vowel = known(word) ?: chosen?.get(number) ?: 0
            val end = word.at.first + word.vowels[vowel.coerceAtMost(word.vowels.lastIndex)] + 1
            append(plain, from, end).append(GRAVE)
            from = end
        }
        append(plain, from, plain.length)
    }

    private fun known(word: StressWord): Int? = word.marked ?: numberStress[word.letters]
}
