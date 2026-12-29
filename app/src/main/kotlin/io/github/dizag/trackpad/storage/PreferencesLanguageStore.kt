package io.github.dizag.trackpad.storage

import android.content.SharedPreferences
import io.github.dizag.trackpad.ui.AppLanguage
import io.github.dizag.trackpad.ui.LanguageStore

/** The language of the application in its private preferences. Anything unreadable is English. */
class PreferencesLanguageStore(open: () -> SharedPreferences) : LanguageStore {
    private val preferences by lazy(open)

    override var current: AppLanguage
        get() = AppLanguage.entries.find { it.tag == stored() } ?: AppLanguage.ENGLISH
        set(value) = preferences.edit().putString(LANGUAGE, value.tag).apply()

    // A value of another type throws.
    private fun stored(): String? = try {
        preferences.getString(LANGUAGE, null)
    } catch (_: ClassCastException) {
        null
    }

    private companion object {
        const val LANGUAGE = "language"
    }
}
