package io.github.dizag.magnifier.core.voice

private const val LETTERS = "абвгдежзийклмнопрстуфхцчшщъьюя"
private const val FIRST_LETTER = 2L
private const val OTHER_LETTER = 1L
private const val NO_WORD = -1L
private const val FEWEST_VOWELS = 2

/** Asks the stress model about all [words] of a sentence at once. */
internal fun stressQuestion(sentence: String, words: List<StressWord>, tokenizer: StressTokenizer): StressBatch {
    val pieces = tokenizer.pieces(sentence.lowercase())
    val letterCount = words.maxOf { it.letters.length }
    val vowelCount = words.maxOf { it.vowels.size }.coerceAtLeast(FEWEST_VOWELS)
    return StressBatch(
        ids = pieces.map { it.number.toLong() }.toLongArray(),
        tokWord = pieces.map { piece -> wordAt(piece.at, words) }.toLongArray(),
        chars = words.flatMap { word -> List(letterCount) { letterNumber(word.letters.getOrNull(it)) } }.toLongArray(),
        vpos = words.flatMap { word -> List(vowelCount) { word.vowels.getOrElse(it) { 0 }.toLong() } }.toLongArray(),
        vmask = words.flatMap { word -> List(vowelCount) { it < word.vowels.size } }.toBooleanArray(),
        cap = words.map { if (it.isCapital) 1f else 0f }.toFloatArray(),
        letterCount = letterCount,
        vowelCount = vowelCount,
    )
}

private fun wordAt(place: Int?, words: List<StressWord>): Long =
    if (place == null) NO_WORD else words.indexOfFirst { place in it.at }.toLong()

private fun letterNumber(letter: Char?): Long = when (letter) {
    null -> 0
    in LETTERS -> LETTERS.indexOf(letter) + FIRST_LETTER
    else -> OTHER_LETTER
}
