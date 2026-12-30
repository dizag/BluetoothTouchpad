package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods

/** A key of the letters panel; [width] is against the others of its row. */
sealed interface LettersKey {
    val width: Float

    /** Sends [usage]. */
    data class Plain(val usage: Int, override val width: Float = 1f) : LettersKey

    /** Goes with other keys: a bit of [Mods]. */
    data class Modifier(val mod: Int, override val width: Float = 1f) : LettersKey
}

/**
 * Where the keys of the letters panel stand: an ANSI keyboard, except that the grave and the
 * backslash are beside the space. So the rows with letters have 13 keys, and the letters are wider.
 */
object LettersLayout {
    val rows: List<List<LettersKey>> = listOf(
        plain(Keys.ESCAPE) + plain(Keys.D1..Keys.D0) + plain(Keys.MINUS, Keys.EQUAL, Keys.BACKSPACE),
        plain(
            Keys.TAB,
            Keys.Q, Keys.W, Keys.E, Keys.R, Keys.T, Keys.Y, Keys.U, Keys.I, Keys.O, Keys.P,
            Keys.LEFT_BRACKET, Keys.RIGHT_BRACKET,
        ),
        plain(
            Keys.CAPS_LOCK,
            Keys.A, Keys.S, Keys.D, Keys.F, Keys.G, Keys.H, Keys.J, Keys.K, Keys.L,
            Keys.SEMICOLON, Keys.APOSTROPHE, Keys.ENTER,
        ),
        listOf(LettersKey.Modifier(Mods.SHIFT)) + plain(
            Keys.Z, Keys.X, Keys.C, Keys.V, Keys.B, Keys.N, Keys.M,
            Keys.COMMA, Keys.PERIOD, Keys.SLASH, Keys.UP_ARROW, Keys.DELETE,
        ),
        listOf(Mods.CTRL, Mods.ALT, Mods.GUI).map { LettersKey.Modifier(it) } +
            plain(Keys.GRAVE) +
            LettersKey.Plain(Keys.SPACE, width = 5f) +
            plain(Keys.BACKSLASH, Keys.LEFT_ARROW, Keys.DOWN_ARROW, Keys.RIGHT_ARROW),
    )

    private fun plain(vararg usages: Int) = plain(usages.asIterable())

    private fun plain(usages: Iterable<Int>): List<LettersKey> = usages.map { LettersKey.Plain(it) }
}
