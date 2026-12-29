package io.github.dizag.trackpad.ui.settings

import io.github.dizag.trackpad.core.settings.SettingsStore

/** What the settings screen needs from the application. */
interface SettingsHost {
    val settingsStore: SettingsStore
}
