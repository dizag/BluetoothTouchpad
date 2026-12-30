package io.github.dizag.magnifier.core.voice

/** What becomes of the words of a text. */
internal interface WordVoice {
    /** @param following the next word, given only to a word with no vowel, which is said together with it */
    fun bulgarian(word: MarkedWord, following: String?): String

    /** Latin words with only spaces between them. */
    fun latin(words: List<String>): String
}

private val stressedBeforeDash = setOf("по", "най")

/** Reads a normalised text word by word with a [voice]. The punctuation stays, and spaces become single. */
internal fun spokenText(normalized: String, voice: WordVoice): String {
    val tokens = spokenTokens(normalized)
    return buildString {
        var at = 0
        while (at < tokens.size) {
            val token = tokens[at++]
            when (token.kind) {
                TokenKind.BULGARIAN -> append(bulgarian(token, tokens.getOrNull(at), tokens.getOrNull(at + 1), voice))
                TokenKind.LATIN -> {
                    val words = mutableListOf(token.text)
                    while (tokens.getOrNull(at)?.kind == TokenKind.SPACE &&
                        tokens.getOrNull(at + 1)?.kind == TokenKind.LATIN
                    ) {
                        words += tokens[at + 1].text
                        at += 2
                    }
                    append(voice.latin(words))
                }
                else -> append(token.text)
            }
        }
    }.singleSpaced()
}

private fun bulgarian(token: SpokenToken, next: SpokenToken?, afterNext: SpokenToken?, voice: WordVoice): String {
    val word = markedWord(token.text)
    val nextWord = afterNext?.takeIf { it.kind == TokenKind.BULGARIAN }?.text
    val isComparison = word.stress == null && word.letters.lowercase() in stressedBeforeDash &&
        next?.text == "-" && nextWord != null
    val following = nextWord?.takeIf { next?.kind == TokenKind.SPACE && word.letters.none { it.isVowel() } }
    return voice.bulgarian(if (isComparison) MarkedWord(word.letters, 0) else word, following?.let(::withoutMarks))
}
