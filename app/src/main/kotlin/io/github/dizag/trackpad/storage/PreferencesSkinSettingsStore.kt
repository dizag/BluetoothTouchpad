package io.github.dizag.trackpad.storage

import android.content.SharedPreferences
import io.github.dizag.trackpad.skin.Background
import io.github.dizag.trackpad.skin.SkinSettings
import io.github.dizag.trackpad.skin.SkinSettingsStore

/** The look of the trackpad in private preferences. The file is read once; later reads come from memory. */
class PreferencesSkinSettingsStore(open: () -> SharedPreferences) : SkinSettingsStore {
    private val preferences by lazy(open)

    @Volatile
    private var cached: SkinSettings? = null

    override var current: SkinSettings
        get() = cached ?: load()

        @Synchronized
        set(value) {
            cached = value
            preferences.edit()
                .putString(BACKGROUND, value.background.name)
                .putBoolean(SHOW_VOICE, value.showVoice)
                .apply()
        }

    // Shares the lock with the setter, so a first read cannot put an older value over a newer one.
    @Synchronized
    private fun load(): SkinSettings = cached ?: read().also { cached = it }

    private fun read(): SkinSettings {
        val default = SkinSettings()
        val name = preferences.stored(default.background.name) { getString(BACKGROUND, it)!! }
        return SkinSettings(
            background = Background.entries.find { it.name == name } ?: default.background,
            showVoice = preferences.stored(default.showVoice) { getBoolean(SHOW_VOICE, it) },
        )
    }

    private companion object {
        const val BACKGROUND = "background"
        const val SHOW_VOICE = "show_voice"
    }
}
