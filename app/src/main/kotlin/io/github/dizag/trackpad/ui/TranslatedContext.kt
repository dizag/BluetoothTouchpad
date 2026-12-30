package io.github.dizag.trackpad.ui

import android.content.Context
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import java.util.Locale

/** What a screen stands on to be in [language], whatever the language of the phone is. */
class TranslatedContext(base: Context, val language: AppLanguage) : ContextThemeWrapper(base, 0) {
    init {
        applyOverrideConfiguration(Configuration().apply { setLocale(Locale.forLanguageTag(language.tag)) })
    }
}
