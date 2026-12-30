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
    fun withNothingStoredTheTrackpadHasHexagonsAndShowsTheVoice() {
        assertEquals(SkinSettings(Background.HEXAGONS, showVoice = true), SkinSettings())
        assertEquals(SkinSettings(), store().current)
    }

    @Test
    fun aChoiceToHaveNothingIsKept() {
        val off = SkinSettings(Background.PLAIN, showVoice = false)
        store().current = off
        assertEquals(off, store().current)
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
    fun aStoredBackgroundOfAnUnknownNameGivesTheDefaultOne() {
        preferences.values["background"] = "SQUARES"
        preferences.values["show_voice"] = false
        assertEquals(SkinSettings(showVoice = false), store().current)
    }

    @Test
    fun aStoredBackgroundOfAnotherTypeGivesTheDefaultOne() {
        preferences.values["background"] = 7
        assertEquals(Background.HEXAGONS, store().current.background)
    }

    @Test
    fun aStoredVoiceChoiceOfAnotherTypeGivesTheDefault() {
        preferences.values["show_voice"] = "no"
        preferences.values["background"] = "TRIANGLES"
        assertEquals(SkinSettings(Background.TRIANGLES, showVoice = true), store().current)
    }
}
