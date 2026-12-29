package io.github.dizag.trackpad.core.layout

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods

/**
 * The US layout. A letter outside it is typed the way of [accents], or, where there is none, as
 * its plain letters.
 */
class LatinLayout(private val accents: Accents) : TextEncoder {
    override fun encode(text: String, capsLock: Boolean): Encoded {
        val strokes = mutableListOf<KeyStroke>()
        val skipped = StringBuilder()
        var typed = 0
        for (char in text) {
            val accented = accents.strokesOf(char, capsLock)
            if (accented != null) {
                strokes += accented
                typed++
                continue
            }
            val plain = PLAIN[char] ?: char.toString()
            for (letter in plain) {
                val stroke = keyOf(letter, capsLock)
                if (stroke == null) {
                    skipped.append(letter)
                } else {
                    strokes += stroke
                    typed++
                }
            }
        }
        return Encoded(strokes, skipped.toString(), typed)
    }

    private fun keyOf(char: Char, capsLock: Boolean): KeyStroke? {
        val stroke = UsKeys.strokeOf(char) ?: return null
        val isLetter = char.lowercaseChar() in 'a'..'z'
        return if (capsLock && isLetter) stroke.copy(mods = stroke.mods xor Mods.SHIFT) else stroke
    }

    private companion object {
        /** What stands for a character that cannot be typed as it is. */
        val PLAIN: Map<Char, String> = buildMap {
            both("áàâäã", "a")
            both("éèêë", "e")
            both("íìîï", "i")
            both("óòôöõ", "o")
            both("úùûü", "u")
            both("ÿ", "y")
            both("ç", "c")
            both("ñ", "n")
            both("œ", "oe")
            both("æ", "ae")
            put('ß', "ss")
            put('’', "'")
            put('‘', "'")
        }

        /** A capital written with two letters begins a word: "Œuvre" is "Oeuvre". */
        fun MutableMap<Char, String>.both(chars: String, plain: String) {
            for (char in chars) {
                put(char, plain)
                put(char.uppercaseChar(), plain.replaceFirstChar { it.uppercaseChar() })
            }
        }
    }
}

/** How a system types letters its US layout has no key for. */
fun interface Accents {
    /** Null if [char] cannot be typed as it is. */
    fun strokesOf(char: Char, capsLock: Boolean): List<KeyStroke>?
}

/** The system has no way to type them. */
object NoAccents : Accents {
    override fun strokesOf(char: Char, capsLock: Boolean): List<KeyStroke>? = null
}

/** On a Mac Option makes the accents, in both the "U.S." and the "ABC" input source. */
object MacAccents : Accents {
    private val strokes: Map<Char, List<KeyStroke>> = buildMap {
        accent(Keys.E, "áéíóú", "aeiou")
        accent(Keys.GRAVE, "àèìòù", "aeiou")
        accent(Keys.I, "âêîôû", "aeiou")
        accent(Keys.U, "äëïöüÿ", "aeiouy")
        accent(Keys.N, "ãñõ", "ano")
        own('ç', Keys.C)
        own('œ', Keys.Q)
        own('æ', Keys.APOSTROPHE)
        put('ß', listOf(KeyStroke(Keys.S, Mods.ALT)))
        put('¿', listOf(KeyStroke(Keys.SLASH, Mods.ALT or Mods.SHIFT)))
    }

    /** With Caps Lock on, a Mac leaves the accent beside the letter, so it is not used then. */
    override fun strokesOf(char: Char, capsLock: Boolean): List<KeyStroke>? =
        if (capsLock) null else strokes[char]

    /** Option and [key] wait for the letter that takes the accent. */
    private fun MutableMap<Char, List<KeyStroke>>.accent(key: Int, chars: String, letters: String) {
        for ((char, letter) in chars.toList().zip(letters.toList())) {
            val dead = KeyStroke(key, Mods.ALT)
            put(char, listOfNotNull(dead, UsKeys.strokeOf(letter)))
            put(char.uppercaseChar(), listOfNotNull(dead, UsKeys.strokeOf(letter.uppercaseChar())))
        }
    }

    private fun MutableMap<Char, List<KeyStroke>>.own(char: Char, key: Int) {
        put(char, listOf(KeyStroke(key, Mods.ALT)))
        put(char.uppercaseChar(), listOf(KeyStroke(key, Mods.ALT or Mods.SHIFT)))
    }
}
