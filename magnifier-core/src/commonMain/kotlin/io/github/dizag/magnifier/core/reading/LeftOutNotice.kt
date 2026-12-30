package io.github.dizag.magnifier.core.reading

import io.github.dizag.magnifier.core.text.ReadingLanguage

/** What the voice says after a page of which lines are left out. It has no number, which could pass for an amount. */
internal fun leftOutNotice(language: ReadingLanguage): String = when (language) {
    ReadingLanguage.BULGARIAN -> "Някои редове не можаха да бъдат разчетени. Сравнете текста със снимката."
    ReadingLanguage.ENGLISH -> "Some lines could not be read. Compare the text with the photo."
    ReadingLanguage.FRENCH -> "Certaines lignes n’ont pas pu être lues. Comparez le texte avec la photo."
}
