package io.github.dizag.trackpad.core.layout

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import kotlin.test.Test
import kotlin.test.assertEquals

class LatinLayoutTest {
    private val mac = LatinLayout(MacAccents)
    private val plain = LatinLayout(NoAccents)

    private fun key(usage: Int, mods: Int = 0) = KeyStroke(usage, mods)

    @Test
    fun everyPrintableAsciiCharacterHasItsOwnKey() {
        val all = (' '..'~').joinToString("")
        val encoded = plain.encode(all, capsLock = false)
        assertEquals("", encoded.skipped)
        assertEquals(all.length, encoded.strokes.toSet().size)
    }

    @Test
    fun capitalsAndMarksTakeShift() {
        assertEquals(
            listOf(key(Keys.H, Mods.SHIFT), key(Keys.I), key(Keys.D1, Mods.SHIFT), key(Keys.SLASH, Mods.SHIFT)),
            plain.encode("Hi!?", false).strokes,
        )
    }

    @Test
    fun capsLockTurnsOnlyLetters() {
        assertEquals(
            listOf(key(Keys.H), key(Keys.I, Mods.SHIFT), key(Keys.D1)),
            plain.encode("Hi1", true).strokes,
        )
    }

    @Test
    fun aMacTypesAccentsWithOption() {
        assertEquals(listOf(key(Keys.E, Mods.ALT), key(Keys.E)), mac.encode("é", false).strokes)
        assertEquals(listOf(key(Keys.GRAVE, Mods.ALT), key(Keys.A, Mods.SHIFT)), mac.encode("À", false).strokes)
        assertEquals(listOf(key(Keys.C, Mods.ALT)), mac.encode("ç", false).strokes)
        assertEquals(1, mac.encode("é", false).typed)
    }

    @Test
    fun withCapsLockAMacGetsPlainLetters() {
        val encoded = mac.encode("é", true)
        assertEquals(listOf(key(Keys.E, Mods.SHIFT)), encoded.strokes)
    }

    @Test
    fun elsewhereLettersArePlain() {
        assertEquals(plain.encode("Ca va, Oeuvre l'ete", false), plain.encode("Ça va, Œuvre l’été", false))
    }

    @Test
    fun whatHasNoKeyIsSkipped() {
        val encoded = plain.encode("a€", false)
        assertEquals("€", encoded.skipped)
        assertEquals(1, encoded.typed)
    }
}
