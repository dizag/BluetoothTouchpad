package io.github.dizag.trackpad.storage

import android.content.SharedPreferences
import io.github.dizag.trackpad.ui.AppLanguage
import io.github.dizag.trackpad.ui.LanguageStore

/** The language of the application in its private preferences. Anything unreadable is English. */
class PreferencesLanguageStore(open: () -> SharedPreferences) : LanguageStore {
    private val preferences by lazy(open)

    override var current: AppLanguage
        get() {
            val tag = preferences.stored<String?>(null) { getString(LANGUAGE, it) }
            return AppLanguage.entries.find { it.tag == tag } ?: AppLanguage.ENGLISH
        }
        set(value) = preferences.edit().putString(LANGUAGE, value.tag).apply()

    private companion object {
        const val LANGUAGE = "language"
    }
}
