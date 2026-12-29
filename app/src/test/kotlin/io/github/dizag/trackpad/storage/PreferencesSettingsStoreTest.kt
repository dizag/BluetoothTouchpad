package io.github.dizag.trackpad.storage

import android.content.SharedPreferences
import io.github.dizag.trackpad.core.settings.Settings
import kotlin.test.Test
import kotlin.test.assertEquals

class PreferencesSettingsStoreTest {
    private val preferences = FakePreferences()

    /** A new store over the same file is what the next process sees. */
    private fun store() = PreferencesSettingsStore { preferences }

    @Test
    fun withNothingStoredTheSpeedIsTheDefault() {
        assertEquals(Settings(), store().current)
    }

    @Test
    fun aSavedSpeedIsReadByTheNextProcess() {
        store().save(Settings(cursorSpeed = 2.5f))
        assertEquals(2.5f, store().current.cursorSpeed)
    }

    @Test
    fun aSavedSpeedIsCurrentAtOnce() {
        val store = store()
        assertEquals(1f, store.current.cursorSpeed)
        store.save(Settings(cursorSpeed = 0.5f))
        assertEquals(0.5f, store.current.cursorSpeed)
    }

    @Test
    fun aStoredValueOfAnotherTypeGivesTheDefault() {
        preferences.values["cursor_speed"] = "fast"
        assertEquals(1f, store().current.cursorSpeed)
    }

    @Test
    fun aStoredValueThatIsNotANumberGivesTheDefault() {
        preferences.values["cursor_speed"] = Float.NaN
        assertEquals(1f, store().current.cursorSpeed)
    }

    @Test
    fun aStoredValueOutsideTheRangeIsBroughtInside() {
        preferences.values["cursor_speed"] = 70f
        assertEquals(4f, store().current.cursorSpeed)
    }

    @Test
    fun aSavedSwipeChoiceIsReadByTheNextProcess() {
        assertEquals(false, store().current.swipeNavigates)
        store().save(Settings(swipeNavigates = true))
        assertEquals(true, store().current.swipeNavigates)
    }

    @Test
    fun aStoredSwipeChoiceOfAnotherTypeGivesTheDefault() {
        preferences.values["swipe_navigates"] = "yes"
        preferences.values["cursor_speed"] = 2f
        assertEquals(Settings(cursorSpeed = 2f), store().current)
    }

    @Test
    fun theTextChoicesAreReadByTheNextProcess() {
        assertEquals(true, store().current.spokenPunctuation)
        assertEquals(false, store().current.newLineIsEnter)
        store().save(Settings(spokenPunctuation = false, newLineIsEnter = true))
        assertEquals(false, store().current.spokenPunctuation)
        assertEquals(true, store().current.newLineIsEnter)
    }

    @Test
    fun theVibrationChoiceIsReadByTheNextProcess() {
        assertEquals(true, store().current.keyVibration)
        store().save(Settings(keyVibration = false))
        assertEquals(false, store().current.keyVibration)
    }

    @Test
    fun readingAgainDoesNotTouchTheFile() {
        val store = store()
        repeat(5) { store.current }
        assertEquals(1, preferences.reads)
    }
}

/** The few calls the store makes, over a map. */
private class FakePreferences : SharedPreferences {
    val values = mutableMapOf<String, Any>()
    var reads = 0

    override fun getFloat(key: String, defValue: Float): Float {
        reads++
        return values[key]?.let { it as Float } ?: defValue
    }

    override fun getBoolean(key: String, defValue: Boolean): Boolean =
        values[key]?.let { it as Boolean } ?: defValue

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any>()

        override fun putFloat(key: String, value: Float) = apply { pending[key] = value }

        override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }

        override fun apply() {
            values.putAll(pending)
        }

        override fun commit(): Boolean = unused()
        override fun putString(key: String, value: String?): SharedPreferences.Editor = unused()
        override fun putStringSet(key: String, values: MutableSet<String>?): SharedPreferences.Editor = unused()
        override fun putInt(key: String, value: Int): SharedPreferences.Editor = unused()
        override fun putLong(key: String, value: Long): SharedPreferences.Editor = unused()
        override fun remove(key: String): SharedPreferences.Editor = unused()
        override fun clear(): SharedPreferences.Editor = unused()
    }

    override fun getAll(): MutableMap<String, *> = unused()
    override fun getString(key: String, defValue: String?): String = unused()
    override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String> = unused()
    override fun getInt(key: String, defValue: Int): Int = unused()
    override fun getLong(key: String, defValue: Long): Long = unused()
    override fun contains(key: String): Boolean = unused()
    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) = unused()

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) = unused()
}

private fun unused(): Nothing = error("The store does not call this")
