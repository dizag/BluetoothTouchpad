package io.github.dizag.trackpad.storage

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
    fun theAccelerationIsReadByTheNextProcessApartFromTheSpeed() {
        store().save(Settings(cursorAcceleration = 2.5f))
        assertEquals(Settings(cursorAcceleration = 2.5f), store().current)
        preferences.values["cursor_acceleration"] = 70f
        assertEquals(4f, store().current.cursorAcceleration)
        preferences.values["cursor_acceleration"] = "fast"
        assertEquals(1f, store().current.cursorAcceleration)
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
    fun theTouchChoicesAreReadByTheNextProcess() {
        store().save(Settings(holdDrag = false, tapDrag = false, visibleButtons = true))
        assertEquals(false, store().current.holdDrag)
        assertEquals(false, store().current.tapDrag)
        assertEquals(true, store().current.visibleButtons)
    }

    @Test
    fun theScrollChoicesAreReadByTheNextProcess() {
        store().save(Settings(scrollSpeed = 2f, scrollInertia = false, scrollInvert = true))
        assertEquals(2f, store().current.scrollSpeed)
        assertEquals(false, store().current.scrollInertia)
        assertEquals(true, store().current.scrollInvert)
    }

    @Test
    fun newChoicesOfAnotherTypeGiveTheDefaults() {
        for (key in listOf("hold_drag", "tap_drag", "visible_buttons", "scroll_speed", "scroll_inertia", "scroll_invert")) {
            preferences.values[key] = "yes"
        }
        assertEquals(Settings(), store().current)
    }

    @Test
    fun aStoredScrollSpeedOutsideTheRangeIsBroughtInside() {
        preferences.values["scroll_speed"] = 70f
        assertEquals(4f, store().current.scrollSpeed)
    }

    @Test
    fun readingAgainDoesNotTouchTheFile() {
        val store = store()
        store.current
        val once = preferences.reads
        repeat(5) { store.current }
        assertEquals(once, preferences.reads)
    }
}
