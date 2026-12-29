package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.settings.SettingsStore

/** What becomes of spoken words; every change is saved as it is made. */
class DictationScreen(private val store: SettingsStore) : SettingsScreen {
    override fun show(rows: ViewGroup) {
        val now = store.current
        rows.addSwitchRow(R.string.spoken_punctuation, now.spokenPunctuation) {
            store.save(store.current.copy(spokenPunctuation = it))
        }
        rows.addChoiceRow(
            R.string.new_line,
            Option(R.string.new_line_shift_enter),
            Option(R.string.new_line_enter, R.string.new_line_enter_note),
            now.newLineIsEnter,
        ) { store.save(store.current.copy(newLineIsEnter = it)) }
    }
}
