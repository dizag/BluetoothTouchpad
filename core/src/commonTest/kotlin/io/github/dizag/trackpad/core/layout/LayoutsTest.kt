package io.github.dizag.trackpad.core.layout

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.layout.LayoutId.BDS
import io.github.dizag.trackpad.core.layout.LayoutId.PHONETIC_NEW
import io.github.dizag.trackpad.core.layout.LayoutId.PHONETIC_TRADITIONAL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val ALPHABET = "абвгдежзийклмнопрстуфхцчшщъьюя"

class LayoutsTest {
    private fun encode(id: LayoutId, text: String, capsLock: Boolean = false) =
        Layouts.get(id).encode(text, capsLock)

    private fun one(id: LayoutId, text: String, capsLock: Boolean = false) =
        encode(id, text, capsLock).strokes.single()

    private fun assertKeys(id: LayoutId, text: String, vararg usages: Int) {
        val encoded = encode(id, text)
        assertEquals("", encoded.skipped)
        assertEquals(usages.map { KeyStroke(it) }, encoded.strokes)
    }

    private fun shift(usage: Int) = KeyStroke(usage, Mods.SHIFT)

    private fun assertStrokes(id: LayoutId, vararg marks: Pair<Char, KeyStroke>) {
        for ((mark, stroke) in marks) {
            assertEquals(listOf(stroke), encode(id, mark.toString()).strokes, "$id $mark")
        }
    }

    @Test
    fun everyLayoutCarriesItsId() {
        for (id in LayoutId.entries) assertEquals(id, Layouts.get(id).id)
    }

    @Test
    fun wholeAlphabetInEveryLayout() {
        for (id in LayoutId.entries) {
            val text = ALPHABET + ALPHABET.uppercase() + "0123456789 .,?!:"
            assertEquals("", encode(id, text).skipped)
        }
    }

    @Test
    fun theProbeTextIsTypedByEveryLayout() {
        for (id in LayoutId.entries) assertEquals("", encode(id, Layouts.PROBE).skipped)
    }

    @Test
    fun theProbeTextShowsTheAccentedI() {
        assertTrue('ѝ' in Layouts.PROBE)
    }

    @Test
    fun noTwoLettersShareAKey() {
        for (id in LayoutId.entries) assertEquals(30, encode(id, ALPHABET).strokes.toSet().size)
    }

    @Test
    fun knownKeys() {
        assertEquals(KeyStroke(Keys.GRAVE), one(PHONETIC_TRADITIONAL, "ч"))
        assertEquals(KeyStroke(Keys.Q), one(PHONETIC_NEW, "ч"))
        assertEquals(KeyStroke(Keys.APOSTROPHE), one(BDS, "ч"))
    }

    @Test
    fun theBdsKeyRows() {
        assertKeys(
            BDS, ",уеишщксдзц;",
            Keys.Q, Keys.W, Keys.E, Keys.R, Keys.T, Keys.Y, Keys.U, Keys.I, Keys.O, Keys.P,
            Keys.LEFT_BRACKET, Keys.RIGHT_BRACKET,
        )
        assertKeys(
            BDS, "ьяаожгтнвмч",
            Keys.A, Keys.S, Keys.D, Keys.F, Keys.G, Keys.H, Keys.J, Keys.K, Keys.L,
            Keys.SEMICOLON, Keys.APOSTROPHE,
        )
        assertKeys(
            BDS, "юйъэфхпрлб",
            Keys.Z, Keys.X, Keys.C, Keys.V, Keys.B, Keys.N, Keys.M, Keys.COMMA, Keys.PERIOD,
            Keys.SLASH,
        )
    }

    @Test
    fun theTraditionalPhoneticKeyRows() {
        assertKeys(
            PHONETIC_TRADITIONAL, "чявертъуиопшщ",
            Keys.GRAVE, Keys.Q, Keys.W, Keys.E, Keys.R, Keys.T, Keys.Y, Keys.U, Keys.I, Keys.O,
            Keys.P, Keys.LEFT_BRACKET, Keys.RIGHT_BRACKET,
        )
        assertKeys(
            PHONETIC_TRADITIONAL, "асдфгхйкл;'ю",
            Keys.A, Keys.S, Keys.D, Keys.F, Keys.G, Keys.H, Keys.J, Keys.K, Keys.L,
            Keys.SEMICOLON, Keys.APOSTROPHE, Keys.BACKSLASH,
        )
        assertKeys(
            PHONETIC_TRADITIONAL, "зьцжбнм,./",
            Keys.Z, Keys.X, Keys.C, Keys.V, Keys.B, Keys.N, Keys.M, Keys.COMMA, Keys.PERIOD,
            Keys.SLASH,
        )
    }

    @Test
    fun theNewPhoneticKeyRows() {
        assertKeys(
            PHONETIC_NEW, "ючшертъуиопящ",
            Keys.GRAVE, Keys.Q, Keys.W, Keys.E, Keys.R, Keys.T, Keys.Y, Keys.U, Keys.I, Keys.O,
            Keys.P, Keys.LEFT_BRACKET, Keys.RIGHT_BRACKET,
        )
        assertKeys(
            PHONETIC_NEW, "асдфгхйкл;'ь",
            Keys.A, Keys.S, Keys.D, Keys.F, Keys.G, Keys.H, Keys.J, Keys.K, Keys.L,
            Keys.SEMICOLON, Keys.APOSTROPHE, Keys.BACKSLASH,
        )
        assertKeys(
            PHONETIC_NEW, "зжцвбнм,./",
            Keys.Z, Keys.X, Keys.C, Keys.V, Keys.B, Keys.N, Keys.M, Keys.COMMA, Keys.PERIOD,
            Keys.SLASH,
        )
    }

    @Test
    fun theBdsMarks() {
        assertEquals(
            listOf(
                KeyStroke(Keys.EQUAL),
                KeyStroke(Keys.Q),
                KeyStroke(Keys.D2, Mods.SHIFT),
                KeyStroke(Keys.D1, Mods.SHIFT),
                KeyStroke(Keys.D7, Mods.SHIFT),
            ),
            encode(BDS, ".,?!:").strokes,
        )
    }

    @Test
    fun thePhoneticMarks() {
        for (id in listOf(PHONETIC_TRADITIONAL, PHONETIC_NEW)) {
            assertEquals(
                listOf(
                    KeyStroke(Keys.PERIOD),
                    KeyStroke(Keys.COMMA),
                    KeyStroke(Keys.SLASH, Mods.SHIFT),
                    KeyStroke(Keys.D1, Mods.SHIFT),
                    KeyStroke(Keys.SEMICOLON, Mods.SHIFT),
                ),
                encode(id, ".,?!:").strokes,
            )
        }
    }

    @Test
    fun theBdsMarksOfAmountsAndPrices() {
        assertStrokes(
            BDS,
            '-' to KeyStroke(Keys.MINUS),
            '=' to shift(Keys.D6),
            '+' to shift(Keys.D3),
            '%' to shift(Keys.D5),
            '"' to shift(Keys.D4),
            '/' to shift(Keys.D8),
            '№' to shift(Keys.D0),
        )
    }

    @Test
    fun thePhoneticMarksOfAmountsAndPrices() {
        for (id in listOf(PHONETIC_TRADITIONAL, PHONETIC_NEW)) {
            assertStrokes(
                id,
                '-' to KeyStroke(Keys.MINUS),
                '=' to KeyStroke(Keys.EQUAL),
                '+' to shift(Keys.EQUAL),
                '%' to shift(Keys.D5),
                '"' to shift(Keys.APOSTROPHE),
                '/' to KeyStroke(Keys.SLASH),
                '№' to shift(Keys.D3),
                '$' to shift(Keys.D4),
                '*' to shift(Keys.D8),
                '(' to shift(Keys.D9),
                ')' to shift(Keys.D0),
            )
        }
    }

    /** It has no key for "$" and "*"; macOS and Windows put the brackets in different places. */
    @Test
    fun bdsSkipsDollarStarAndBrackets() {
        val encoded = encode(BDS, "$*()")
        assertEquals("$*()", encoded.skipped)
        assertEquals(emptyList(), encoded.strokes)
    }

    @Test
    fun theAmountsOfARecipeAreTypedWhole() {
        for (id in LayoutId.entries) assertEquals("", encode(id, "1/2 - 10-12 %").skipped)
    }

    @Test
    fun digitsAndSpaceStayInPlace() {
        val keys = listOf(
            Keys.D0, Keys.D1, Keys.D2, Keys.D3, Keys.D4, Keys.D5, Keys.D6, Keys.D7, Keys.D8,
            Keys.D9, Keys.SPACE,
        )
        for (id in LayoutId.entries) {
            assertEquals(keys.map { KeyStroke(it) }, encode(id, "0123456789 ").strokes)
        }
    }

    @Test
    fun capsLockFlipsLettersOnly() {
        val strokes = encode(PHONETIC_TRADITIONAL, "Аа?", capsLock = true).strokes
        assertEquals(listOf(0, Mods.SHIFT, Mods.SHIFT), strokes.map { it.mods })
    }

    @Test
    fun softSignNeverTakesShift() {
        for (id in LayoutId.entries) for (capsLock in listOf(false, true)) {
            val plain = one(id, "ь")
            assertEquals(0, plain.mods)
            assertEquals(plain, one(id, "ь", capsLock))
            assertEquals(plain, one(id, "Ь", capsLock))
        }
    }

    @Test
    fun accentedIIsShiftedSoftSign() {
        for (id in LayoutId.entries) for (capsLock in listOf(false, true)) {
            val shifted = one(id, "ь").copy(mods = Mods.SHIFT)
            assertEquals(shifted, one(id, "ѝ", capsLock))
            assertEquals(shifted, one(id, "Ѝ", capsLock))
        }
    }

    @Test
    fun unknownCharactersAreReported() {
        val encoded = encode(BDS, "а€б")
        assertEquals("€", encoded.skipped)
        assertEquals(2, encoded.strokes.size)
    }

    @Test
    fun skippedCharactersKeepOrderAndRepeats() {
        val encoded = encode(BDS, "z\nа€z")
        assertEquals("z\n€z", encoded.skipped)
        assertEquals(listOf(KeyStroke(Keys.D)), encoded.strokes)
    }
}
