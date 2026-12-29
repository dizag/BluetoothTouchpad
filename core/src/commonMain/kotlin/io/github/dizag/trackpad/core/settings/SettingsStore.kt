package io.github.dizag.trackpad.core.settings

/** Keeps the settings between processes. */
interface SettingsStore {
    /** The settings as last saved, always valid. Cheap, and safe to read from any thread. */
    val current: Settings

    fun save(settings: Settings)
}
