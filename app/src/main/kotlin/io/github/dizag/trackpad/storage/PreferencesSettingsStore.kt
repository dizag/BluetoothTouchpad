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
        preferences().edit()
            .putFloat(CURSOR_SPEED, valid.cursorSpeed)
            .putBoolean(SWIPE_NAVIGATES, valid.swipeNavigates)
            .apply()
    }

    private fun read(): Settings {
        val default = Settings()
        return Settings(
            cursorSpeed = stored(default.cursorSpeed) { getFloat(CURSOR_SPEED, it) },
            swipeNavigates = stored(default.swipeNavigates) { getBoolean(SWIPE_NAVIGATES, it) },
        ).sanitized()
    }

    /** One value; [default] also if something of another type is stored. */
    private fun <T> stored(default: T, read: SharedPreferences.(T) -> T): T = try {
        preferences().read(default)
    } catch (_: ClassCastException) {
        default
    }

    private companion object {
        const val CURSOR_SPEED = "cursor_speed"
        const val SWIPE_NAVIGATES = "swipe_navigates"
    }
}
