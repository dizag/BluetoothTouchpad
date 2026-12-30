package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.skin.Background
import io.github.dizag.trackpad.skin.SkinSettingsStore

/** How the trackpad looks; every change is saved as it is made. */
class LookScreen(private val store: SkinSettingsStore) : SettingsScreen {
    override fun show(rows: ViewGroup) {
        val now = store.current
        rows.addRadioRow(
            R.string.background,
            Background.entries,
            now.background,
            { rows.context.getString(name(it)) },
        ) { store.current = store.current.copy(background = it) }
        rows.addSwitchRow(R.string.show_voice, now.showVoice) {
            store.current = store.current.copy(showVoice = it)
        }
        rows.addTextRow(rows.context.getString(R.string.look_note))
    }

    private fun name(background: Background) = when (background) {
        Background.PLAIN -> R.string.background_plain
        Background.HEXAGONS -> R.string.background_hexagons
        Background.TRIANGLES -> R.string.background_triangles
    }
}
