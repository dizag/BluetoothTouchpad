package io.github.dizag.magnifier.core.voice

/** Words that are often in capitals and are not acronyms. */
private val words = setOf(
    "STOP", "SALE", "HELP", "WOW", "LOVE", "GAME", "OVER", "FREE", "OPEN", "CLOSED", "EXIT", "BOSS", "PUSH", "PULL",
    "YES", "NEW", "HELLO", "THE", "END", "SORRY", "PLEASE", "POLICE", "TAXI", "HOTEL",
)
private const val LATIN_VOWELS = "aeiouy"
private val unreadable = pattern("""[^$LATIN_VOWELS\d]{3}|\d""")

/** Latin acronyms: known ones by the dictionary, those that look like a word as a word, others by letters. */
internal fun latinCapitals(acronyms: Map<String, String>): List<TextRule> = listOf(
    PatternRule("""(?<![\w+\-])(?:[A-Z]{2,6}\d{0,3}|[A-Z]\d{1,3}|WiFi)(?![\w+])""") { found ->
        val word = found.whole
        when {
            word == "OK" -> "оке${GRAVE}й"
            word in acronyms -> acronyms.getValue(word)
            word in words || looksLikeWord(word.lowercase()) -> word.lowercase()
            else -> spelled(word)
        }
    },
    PatternRule("""(?<=[\u0300а-я])-([A-Z])(?![\w+])""") { " ${spelled(it[1])}" },
)

private fun looksLikeWord(word: String) =
    word.length >= 4 && word.count { it in LATIN_VOWELS } >= 2 && !unreadable.containsMatchIn(word)
