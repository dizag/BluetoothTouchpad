package io.github.dizag.magnifier

import android.content.Context
import io.github.dizag.magnifier.core.text.TextOutlet

/** What the magnifier needs from the application it is in. The application itself implements it. */
interface MagnifierHost {
    /** They outlive every screen. */
    val magnifierParts: MagnifierParts

    /** Where the text of a page can be sent. */
    val outlet: TextOutlet

    /** What a screen stands on instead of [base], to be in the language chosen in the application. */
    fun inChosenLanguage(base: Context): Context
}
