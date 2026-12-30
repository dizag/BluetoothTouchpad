package io.github.dizag.trackpad.skin

/** What the trackpad shows behind the finger. */
enum class Background { PLAIN, HEXAGONS, TRIANGLES }

/** The look the user chose; by default the skin draws nothing. */
data class SkinSettings(val background: Background = Background.PLAIN, val showVoice: Boolean = false)

/** The choices, kept across restarts. Read and written from any thread. */
interface SkinSettingsStore {
    var current: SkinSettings
}

/** Who has the store of the look. */
interface SkinSettingsHost {
    val skinSettingsStore: SkinSettingsStore
}
