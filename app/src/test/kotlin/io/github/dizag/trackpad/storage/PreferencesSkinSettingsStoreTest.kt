package io.github.dizag.trackpad.storage

import io.github.dizag.trackpad.skin.Background
import io.github.dizag.trackpad.skin.SkinSettings
import kotlin.test.Test
import kotlin.test.assertEquals

class PreferencesSkinSettingsStoreTest {
    private val preferences = FakePreferences()

    /** A new store over the same file is what the next process sees. */
    private fun store() = PreferencesSkinSettingsStore { preferences }

    @Test
    fun withNothingStoredTheTrackpadIsPlainAndTheVoiceNotShown() {
        assertEquals(SkinSettings(Background.PLAIN, showVoice = false), store().current)
    }

    @Test
    fun bothChoicesAreReadByTheNextProcess() {
        Background.entries.forEach {
            val chosen = SkinSettings(it, showVoice = true)
            store().current = chosen
            assertEquals(chosen, store().current)
        }
    }

    @Test
    fun aSavedChoiceIsCurrentAtOnce() {
        val store = store()
        assertEquals(SkinSettings(), store.current)
        store.current = SkinSettings(Background.TRIANGLES, showVoice = true)
        assertEquals(SkinSettings(Background.TRIANGLES, showVoice = true), store.current)
    }

    @Test
    fun aStoredBackgroundOfAnUnknownNameGivesThePlainOne() {
        preferences.values["background"] = "SQUARES"
        preferences.values["show_voice"] = true
        assertEquals(SkinSettings(showVoice = true), store().current)
    }

    @Test
    fun aStoredBackgroundOfAnotherTypeGivesThePlainOne() {
        preferences.values["background"] = 7
        assertEquals(Background.PLAIN, store().current.background)
    }

    @Test
    fun aStoredVoiceChoiceOfAnotherTypeGivesNo() {
        preferences.values["show_voice"] = "yes"
        preferences.values["background"] = "HEXAGONS"
        assertEquals(SkinSettings(Background.HEXAGONS), store().current)
    }
}
