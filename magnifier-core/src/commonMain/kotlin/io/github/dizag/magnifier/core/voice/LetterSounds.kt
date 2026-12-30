package io.github.dizag.magnifier.core.voice

private const val STRESS = "ˈ"
private const val SOFT = "ʲ"
private const val HARD_L = "ɫ"

private val vowels = mapOf(
    'а' to "a", 'е' to "ɛ", 'и' to "i", 'о' to "ɔ", 'у' to "u", 'ъ' to "ɤ", 'ю' to "u", 'я' to "a",
)
private val consonants = mapOf(
    'б' to "b", 'в' to "v", 'г' to "ɡ", 'д' to "d", 'ж' to "ʒ", 'з' to "z", 'й' to "j", 'к' to "k", 'л' to "l",
    'м' to "m", 'н' to "n", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'ф' to "f", 'х' to "x", 'ц' to "ts",
    'ч' to "tʃ", 'ш' to "ʃ",
)
private val oneSoundPairs = mapOf("дж" to "dʒ", "дз" to "dz")

private val voicelessOf =
    mapOf("b" to "p", "d" to "t", "ɡ" to "k", "v" to "f", "z" to "s", "ʒ" to "ʃ", "dz" to "ts", "dʒ" to "tʃ")
private val voicedOf = voicelessOf.entries.associate { (voiced, voiceless) -> voiceless to voiced }
private val voicelessSounds = voicedOf.keys + "x"
private val frontVowels = setOf("ɛ", "i")

private class Sound(
    val symbol: String,
    val isVowel: Boolean = false,
    val stressed: Boolean = false,
    val soft: Boolean = false,
) {
    val isObstruent get() = !isVowel && isObstruent(symbol)

    fun with(symbol: String = this.symbol, soft: Boolean = this.soft) = Sound(symbol, isVowel, stressed, soft)
}

private fun isObstruent(symbol: String) = symbol in voicelessOf || symbol in voicelessSounds

/**
 * The sounds of a Bulgarian word in small letters.
 *
 * @param stress which vowel is stressed, or null for none
 * @param following the word that is said together with this one, or null when there is a pause between them
 */
internal fun wordSounds(word: String, stress: Int?, following: String?): String {
    val sounds = voiced(soundsOfLetters(word, stress), following)
    return sounds.withIndex().joinToString("") { (at, sound) ->
        when {
            sound.isVowel -> if (sound.stressed) STRESS + sound.symbol else sound.symbol
            sound.soft -> sound.symbol + SOFT
            sound.symbol == "l" && sounds.getOrNull(at + 1)?.symbol !in frontVowels -> HARD_L
            else -> sound.symbol
        }
    }
}

private fun soundsOfLetters(word: String, stress: Int?): List<Sound> {
    val sounds = mutableListOf<Sound>()
    var vowelsBefore = 0
    var at = 0
    while (at < word.length) {
        val letter = word[at]
        val pair = oneSoundPairs[word.substring(at, minOf(at + 2, word.length))]
        val vowel = vowels[letter]
        when {
            pair != null -> sounds += Sound(pair).also { at++ }
            vowel != null -> {
                val afterJ = word.getOrNull(at - 1) == 'ь' || sounds.lastOrNull()?.symbol == "j"
                if (letter in "юя") sounds.softenOrAddJ(canSoften = !afterJ)
                sounds += Sound(vowel, isVowel = true, stressed = vowelsBefore++ == stress)
            }
            letter == 'ь' -> sounds.softenOrAddJ(canSoften = true)
            letter == 'щ' -> sounds += listOf(Sound("ʃ"), Sound("t"))
            else -> sounds += Sound(requireNotNull(consonants[letter]) { "a letter has no sound" })
        }
        at++
    }
    return sounds
}

private fun MutableList<Sound>.softenOrAddJ(canSoften: Boolean) {
    val last = lastOrNull()
    if (canSoften && last != null && !last.isVowel) set(lastIndex, last.with(soft = true)) else add(Sound("j"))
}

/** A consonant is voiced or not like the one after it, and is not voiced before a pause. */
private fun voiced(sounds: List<Sound>, following: String?): List<Sound> {
    var next = following?.ifEmpty { null }?.let(::firstObstruent)
    return sounds.asReversed().map { sound ->
        val said = if (sound.isObstruent) sound.with(symbol = voicedLike(next, sound.symbol)) else sound
        next = if (said.isObstruent) said.symbol else ""
        said
    }.asReversed()
}

private fun voicedLike(next: String?, symbol: String): String = when (next) {
    null, in voicelessSounds -> voicelessOf[symbol]
    "v" -> null
    in voicelessOf -> voicedOf[symbol]
    else -> null
} ?: symbol

/** The sound with which a word begins when it is one that changes the sound before it, else an empty text. */
private fun firstObstruent(word: String): String {
    val small = word.lowercase()
    val first = soundsOfLetters(small.take(1), null).first().symbol
    return (oneSoundPairs[small.take(2)] ?: first).takeIf(::isObstruent).orEmpty()
}
