package io.github.dizag.magnifier.ui

import android.view.View
import io.github.dizag.magnifier.R
import io.github.dizag.magnifier.core.text.ReadingLanguage

/** The buttons for the language of the voice. Null is the language that the page is found to be in. */
class LanguageRow(root: View, onChosen: (ReadingLanguage?) -> Unit) {
    private val buttons: Map<ReadingLanguage?, View> = mapOf(
        null to R.id.language_auto,
        ReadingLanguage.BULGARIAN to R.id.language_bulgarian,
        ReadingLanguage.ENGLISH to R.id.language_english,
        ReadingLanguage.FRENCH to R.id.language_french,
    ).mapValues { (_, id) -> root.findViewById(id) }

    init {
        buttons.forEach { (language, button) -> button.setOnClickListener { onChosen(language) } }
    }

    fun show(chosen: ReadingLanguage?) = buttons.forEach { (language, button) -> button.isSelected = language == chosen }
}
