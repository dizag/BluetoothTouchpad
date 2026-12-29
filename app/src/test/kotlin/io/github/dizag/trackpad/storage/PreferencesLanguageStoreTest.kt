package io.github.dizag.trackpad.storage

import io.github.dizag.trackpad.ui.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

class PreferencesLanguageStoreTest {
    private val preferences = FakePreferences()

    /** A new store over the same file is what the next process sees. */
    private fun store() = PreferencesLanguageStore { preferences }

    @Test
    fun withNothingChosenItIsEnglish() {
        assertEquals(AppLanguage.ENGLISH, store().current)
    }

    @Test
    fun aChosenLanguageIsCurrentAtOnceAndInTheNextProcess() {
        val store = store()
        AppLanguage.entries.forEach {
            store.current = it
            assertEquals(it, store.current)
            assertEquals(it, store().current)
        }
    }

    @Test
    fun aStoredValueThatIsNoLanguageGivesEnglish() {
        preferences.values["language"] = "de"
        assertEquals(AppLanguage.ENGLISH, store().current)
        preferences.values["language"] = 7
        assertEquals(AppLanguage.ENGLISH, store().current)
    }
}
