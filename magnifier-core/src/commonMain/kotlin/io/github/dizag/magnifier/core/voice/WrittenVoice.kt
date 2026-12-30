package io.github.dizag.magnifier.core.voice

/** Keeps the words in letters, with the marks of stress that the text had. */
internal object WrittenVoice : WordVoice {
    override fun bulgarian(word: MarkedWord, following: String?): String =
        word.stress?.let { stressed(word.letters, it) } ?: word.letters

    override fun latin(words: List<String>): String = words.joinToString(" ")
}
