package io.github.dizag.trackpad.storage

import android.content.SharedPreferences
import io.github.dizag.trackpad.core.settings.Settings
import io.github.dizag.trackpad.core.settings.SettingsStore

/** The settings in private preferences. The file is read once; later reads come from memory. */
class PreferencesSettingsStore(private val preferences: () -> SharedPreferences) : SettingsStore {
    @Volatile
    private var cached: Settings? = null

    override val current: Settings get() = cached ?: load()

    // Shares the lock with save, so a first read cannot put an older value over a newer one.
    @Synchronized
    private fun load(): Settings = cached ?: read().also { cached = it }

    @Synchronized
    override fun save(settings: Settings) {
        val valid = settings.sanitized()
        cached = valid
        preferences().edit().putFloat(CURSOR_SPEED, valid.cursorSpeed).apply()
    }

    private fun read(): Settings {
        val default = Settings()
        val speed = try {
            preferences().getFloat(CURSOR_SPEED, default.cursorSpeed)
        } catch (_: ClassCastException) {
            default.cursorSpeed
        }
        return Settings(cursorSpeed = speed).sanitized()
    }

    private companion object {
        const val CURSOR_SPEED = "cursor_speed"
    }
}
