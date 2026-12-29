package io.github.dizag.trackpad.core.hid

import kotlin.test.Test
import kotlin.test.assertEquals

class KeysTest {
    @Test
    fun lettersFollowUsagePageSeven() {
        val letters = with(Keys) {
            listOf(A, B, C, D, E, F, G, H, I, J, K, L, M, N, O, P, Q, R, S, T, U, V, W, X, Y, Z)
        }

        assertEquals((0x04..0x1D).toList(), letters)
    }

    @Test
    fun digitsStartAtOneAndEndAtZero() {
        val digits = with(Keys) { listOf(D1, D2, D3, D4, D5, D6, D7, D8, D9, D0) }

        assertEquals((0x1E..0x27).toList(), digits)
    }

    @Test
    fun editingAndPunctuationKeys() {
        val keys = with(Keys) {
            listOf(
                ENTER, ESCAPE, BACKSPACE, TAB, SPACE, MINUS, EQUAL, LEFT_BRACKET, RIGHT_BRACKET,
                BACKSLASH, SEMICOLON, APOSTROPHE, GRAVE, COMMA, PERIOD, SLASH, CAPS_LOCK,
            )
        }

        // 0x32 is the non-US "#" key, which is not used.
        assertEquals((0x28..0x31).toList() + (0x33..0x39).toList(), keys)
    }

    @Test
    fun functionAndNavigationKeys() {
        val functionKeys = with(Keys) { listOf(F1, F2, F3, F4, F5, F6, F7, F8, F9, F10, F11, F12) }

        assertEquals((0x3A..0x45).toList(), functionKeys)
        assertEquals(0x4B, Keys.PAGE_UP)
        assertEquals(0x4E, Keys.PAGE_DOWN)
        assertEquals(0x4F, Keys.RIGHT_ARROW)
        assertEquals(0x50, Keys.LEFT_ARROW)
        assertEquals(0x51, Keys.DOWN_ARROW)
        assertEquals(0x52, Keys.UP_ARROW)
    }

    @Test
    fun keypadOperators() {
        val keys = with(Keys) { listOf(KEYPAD_DIVIDE, KEYPAD_MULTIPLY, KEYPAD_MINUS, KEYPAD_PLUS) }

        assertEquals((0x54..0x57).toList(), keys)
    }
}
