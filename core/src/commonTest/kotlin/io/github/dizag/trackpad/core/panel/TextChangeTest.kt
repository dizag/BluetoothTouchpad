package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.panel.TextChange.CARET_MOVED
import io.github.dizag.trackpad.core.panel.TextChange.NONE
import io.github.dizag.trackpad.core.panel.TextChange.SPACED
import io.github.dizag.trackpad.core.panel.TextChange.TYPED
import kotlin.test.Test
import kotlin.test.assertEquals

class TextChangeTest {
    @Test
    fun lettersDigitsMarksAndBackspaceType() {
        val marks = listOf(
            Keys.MINUS, Keys.EQUAL, Keys.LEFT_BRACKET, Keys.RIGHT_BRACKET, Keys.BACKSLASH, Keys.SEMICOLON,
            Keys.APOSTROPHE, Keys.GRAVE, Keys.COMMA, Keys.PERIOD, Keys.SLASH, Keys.EUROPEAN,
            Keys.KEYPAD_DIVIDE, Keys.KEYPAD_MULTIPLY, Keys.KEYPAD_MINUS, Keys.KEYPAD_PLUS,
        )
        for (usage in (Keys.A..Keys.Z) + (Keys.D1..Keys.D0) + marks + Keys.BACKSPACE) {
            assertEquals(TYPED, KeyStroke(usage).textChange(), "$usage")
            assertEquals(TYPED, KeyStroke(usage, Mods.SHIFT).textChange(), "shifted $usage")
        }
    }

    @Test
    fun aSpaceIsToldApart() {
        assertEquals(SPACED, KeyStroke(Keys.SPACE).textChange())
        assertEquals(SPACED, KeyStroke(Keys.SPACE, Mods.SHIFT).textChange())
    }

    @Test
    fun theseTakeTheCaretAway() {
        val away = listOf(
            Keys.ENTER, Keys.TAB, Keys.ESCAPE,
            Keys.UP_ARROW, Keys.DOWN_ARROW, Keys.LEFT_ARROW, Keys.RIGHT_ARROW,
            Keys.PAGE_UP, Keys.PAGE_DOWN,
        ) + (Keys.F1..Keys.F12)
        away.forEach { assertEquals(CARET_MOVED, KeyStroke(it).textChange(), "$it") }
    }

    @Test
    fun whatIsBeforeTheCaretStaysWithTheseTwo() {
        assertEquals(NONE, KeyStroke(Keys.CAPS_LOCK).textChange())
        assertEquals(NONE, KeyStroke(Keys.DELETE).textChange())
    }

    @Test
    fun aShortcutMayDoAnything() {
        for (mod in listOf(Mods.CTRL, Mods.ALT, Mods.GUI, Mods.GUI or Mods.SHIFT)) {
            for (usage in listOf(Keys.V, Keys.SPACE, Keys.DELETE)) {
                assertEquals(CARET_MOVED, KeyStroke(usage, mod).textChange(), "$mod $usage")
            }
        }
    }
}
