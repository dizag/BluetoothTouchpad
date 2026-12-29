package io.github.dizag.trackpad.core.layout

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods

/** What each key types on the US layout with Caps Lock off. */
internal object UsKeys {
    private val strokes: Map<Char, KeyStroke> = buildMap {
        // The usages of the letters follow the alphabet.
        for (letter in 'a'..'z') pair(Keys.A + (letter - 'a'), letter, letter.uppercaseChar())
        // Those of the digits go from 1 to 9 and end with 0.
        "1234567890".zip("!@#$%^&*()").forEachIndexed { index, (digit, mark) ->
            pair(Keys.D1 + index, digit, mark)
        }
        pair(Keys.MINUS, '-', '_')
        pair(Keys.EQUAL, '=', '+')
        pair(Keys.LEFT_BRACKET, '[', '{')
        pair(Keys.RIGHT_BRACKET, ']', '}')
        pair(Keys.BACKSLASH, '\\', '|')
        pair(Keys.GRAVE, '`', '~')
        pair(Keys.SEMICOLON, ';', ':')
        pair(Keys.APOSTROPHE, '\'', '"')
        pair(Keys.COMMA, ',', '<')
        pair(Keys.PERIOD, '.', '>')
        pair(Keys.SLASH, '/', '?')
        put(' ', KeyStroke(Keys.SPACE))
    }

    fun strokeOf(char: Char): KeyStroke? = strokes[char]

    private fun MutableMap<Char, KeyStroke>.pair(key: Int, plain: Char, shifted: Char) {
        put(plain, KeyStroke(key))
        put(shifted, KeyStroke(key, Mods.SHIFT))
    }
}
