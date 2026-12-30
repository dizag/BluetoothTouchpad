package io.github.dizag.trackpad.core.layout

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods

/** The Bulgarian layouts, written as what each key types. */
object Layouts {
    /** Typed on the computer so that the user can see whether the chosen layout is right. */
    const val PROBE = "чшщъьѝюяжв йцф ЧШЩ .,?!"

    fun get(id: LayoutId): Layout = when (id) {
        LayoutId.BDS -> bds
        LayoutId.PHONETIC_TRADITIONAL -> phoneticTraditional
        LayoutId.PHONETIC_NEW -> phoneticNew
    }

    private const val SOFT_SIGN = 'ь'
    private const val ACCENTED_I = 'ѝ'

    // The keys of each row from left to right.
    private val DIGITS = listOf(
        Keys.D1, Keys.D2, Keys.D3, Keys.D4, Keys.D5,
        Keys.D6, Keys.D7, Keys.D8, Keys.D9, Keys.D0,
    )
    private val GRAVE = listOf(Keys.GRAVE)
    private val TOP = listOf(
        Keys.Q, Keys.W, Keys.E, Keys.R, Keys.T, Keys.Y,
        Keys.U, Keys.I, Keys.O, Keys.P, Keys.LEFT_BRACKET, Keys.RIGHT_BRACKET,
    )
    private val HOME = listOf(
        Keys.A, Keys.S, Keys.D, Keys.F, Keys.G, Keys.H,
        Keys.J, Keys.K, Keys.L, Keys.SEMICOLON, Keys.APOSTROPHE,
    )
    private val BACKSLASH = listOf(Keys.BACKSLASH)
    private val BOTTOM = listOf(
        Keys.Z, Keys.X, Keys.C, Keys.V, Keys.B,
        Keys.N, Keys.M, Keys.COMMA, Keys.PERIOD, Keys.SLASH,
    )

    private val bds = Layout(
        LayoutId.BDS,
        common() +
            row(TOP, ",уеишщксдзц;") +
            row(HOME, "ьяаожгтнвмч") +
            row(BOTTOM, "юйъэфхпрлб") +
            mapOf(
                '.' to KeyStroke(Keys.EQUAL),
                '?' to shift(Keys.D2),
                ':' to shift(Keys.D7),
                '=' to shift(Keys.D6),
                '+' to shift(Keys.D3),
                '"' to shift(Keys.D4),
                '/' to shift(Keys.D8),
                '№' to shift(Keys.D0),
            ),
    )

    private val phoneticTraditional = Layout(
        LayoutId.PHONETIC_TRADITIONAL,
        common() + phoneticMarks() +
            row(GRAVE, "ч") +
            row(TOP, "явертъуиопшщ") +
            row(HOME, "асдфгхйкл;'") +
            row(BACKSLASH, "ю") +
            row(BOTTOM, "зьцжбнм,./"),
    )

    // Its soft sign key is taken to act as in the other two layouts; that is not verified.
    private val phoneticNew = Layout(
        LayoutId.PHONETIC_NEW,
        common() + phoneticMarks() +
            row(GRAVE, "ю") +
            row(TOP, "чшертъуиопящ") +
            row(HOME, "асдфгхйкл;'") +
            row(BACKSLASH, "ь") +
            row(BOTTOM, "зжцвбнм,./"),
    )

    /** Digits, space, "!", "-" and "%" are where they are on every layout. */
    private fun common(): Map<Char, KeyStroke> =
        row(DIGITS, "1234567890") + mapOf(
            ' ' to KeyStroke(Keys.SPACE),
            '!' to shift(Keys.D1),
            '-' to KeyStroke(Keys.MINUS),
            '%' to shift(Keys.D5),
        )

    // "/" is in the bottom row of both.
    private fun phoneticMarks(): Map<Char, KeyStroke> = mapOf(
        '?' to shift(Keys.SLASH),
        ':' to shift(Keys.SEMICOLON),
        '=' to KeyStroke(Keys.EQUAL),
        '+' to shift(Keys.EQUAL),
        '"' to shift(Keys.APOSTROPHE),
        '№' to shift(Keys.D3),
        '$' to shift(Keys.D4),
        '*' to shift(Keys.D8),
        '(' to shift(Keys.D9),
        ')' to shift(Keys.D0),
    )

    /** [chars] are what [keys] type, left to right; a capital letter is Shift and the same key. */
    private fun row(keys: List<Int>, chars: String): Map<Char, KeyStroke> = buildMap {
        for ((char, key) in chars.toList().zip(keys)) {
            if (char == SOFT_SIGN) {
                putSoftSign(key)
            } else {
                put(char, KeyStroke(key))
                val capital = char.uppercaseChar()
                if (capital != char) put(capital, shift(key))
            }
        }
    }

    // Shift on this key types "ѝ", not the capital; the capital comes only with Caps Lock.
    private fun MutableMap<Char, KeyStroke>.putSoftSign(key: Int) {
        put(SOFT_SIGN, KeyStroke(key))
        put(SOFT_SIGN.uppercaseChar(), KeyStroke(key))
        put(ACCENTED_I, shift(key))
        put(ACCENTED_I.uppercaseChar(), shift(key))
    }

    private fun shift(key: Int) = KeyStroke(key, Mods.SHIFT)
}
