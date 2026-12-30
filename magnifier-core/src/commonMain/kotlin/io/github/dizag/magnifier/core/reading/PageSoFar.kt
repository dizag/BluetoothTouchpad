package io.github.dizag.magnifier.core.reading

import io.github.dizag.magnifier.core.text.LanguageGuess
import io.github.dizag.magnifier.core.text.PageCleaner
import io.github.dizag.magnifier.core.text.PageLine
import io.github.dizag.magnifier.core.text.PageText
import io.github.dizag.magnifier.core.text.ReadingLanguage

/** The text of one page, growing as its lines are recognised, and the language it is in. */
internal class PageSoFar(private val cleaner: PageCleaner) {
    private val lines = mutableListOf<PageLine>()
    private var decided: ReadingLanguage? = null

    var content = PageText(emptyList())
        private set
    val text: String get() = content.text

    /** Digits alone say nothing about the language. The first letters decide it for the whole page. */
    val isLanguageDecided: Boolean get() = decided != null
    val language: ReadingLanguage get() = decided ?: LanguageGuess.of(text)

    fun add(more: List<PageLine>) {
        lines += more
        content = cleaner.clean(lines)
        if (decided == null && text.any { it.isLetter() }) decided = LanguageGuess.of(text)
    }
}
