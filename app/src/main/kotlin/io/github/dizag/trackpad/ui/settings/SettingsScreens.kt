package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.R

/** One screen of the settings: it puts its rows into the place given to it. */
interface SettingsScreen {
    fun show(rows: ViewGroup)
}

/** A screen as the list knows it; [key] names it in the intent that opens it. */
class SettingsEntry(val key: String, val title: Int, val create: (SettingsHost) -> SettingsScreen)

/** The screens in the order of the list. */
val settingsEntries = listOf(
    SettingsEntry("touch", R.string.settings_touch) { TouchScreen(it.settingsStore) },
    SettingsEntry("scroll", R.string.settings_scroll) { ScrollScreen(it.settingsStore) },
    SettingsEntry("dictation", R.string.settings_dictation) { DictationScreen(it.settingsStore) },
)
