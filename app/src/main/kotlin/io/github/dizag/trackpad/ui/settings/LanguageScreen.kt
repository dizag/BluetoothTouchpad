package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.ui.AppLanguage
import io.github.dizag.trackpad.ui.LanguageStore

/** The language of the whole application. Each is named in itself, so anyone finds their own. */
class LanguageScreen(
    private val store: LanguageStore,
    private val navigation: SettingsNavigation,
) : SettingsScreen {
    override fun show(rows: ViewGroup) = rows.addRadioRow(
        R.string.app_language,
        AppLanguage.entries,
        store.current,
        { rows.context.getString(name(it)) },
    ) {
        store.current = it
        navigation.languageChanged()
    }

    private fun name(language: AppLanguage) = when (language) {
        AppLanguage.ENGLISH -> R.string.language_name_english
        AppLanguage.BULGARIAN -> R.string.language_name_bulgarian
        AppLanguage.FRENCH -> R.string.language_name_french
    }
}
