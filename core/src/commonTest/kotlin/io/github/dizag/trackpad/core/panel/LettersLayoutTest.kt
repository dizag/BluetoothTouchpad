package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.panel.LettersKey.Modifier
import io.github.dizag.trackpad.core.panel.LettersKey.Plain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LettersLayoutTest {
    private val rows = LettersLayout.rows
    private val plain = rows.flatten().filterIsInstance<Plain>().map { it.usage }

    @Test
    fun theLettersStandAsOnAnAnsiKeyboard() {
        fun letters(row: Int) = rows[row].filterIsInstance<Plain>()
            .filter { it.usage in Keys.A..Keys.Z }
            .joinToString("") { ('A' + it.usage - Keys.A).toString() }
        assertEquals(listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM"), (1..3).map(::letters))
    }

    @Test
    fun everyKeyOfTheMainBlockIsThereOnce() {
        val marks = (Keys.D1..Keys.SLASH).filter { it != 0x32 }
        val others = listOf(Keys.CAPS_LOCK, Keys.DELETE) + (Keys.RIGHT_ARROW..Keys.UP_ARROW)
        assertEquals(((Keys.A..Keys.Z) + marks + others).sorted(), plain.sorted())
        val mods = rows.flatten().filterIsInstance<Modifier>().map { it.mod }
        assertEquals(listOf(Mods.SHIFT, Mods.CTRL, Mods.ALT, Mods.GUI), mods)
    }

    /** Beside the strip a phone leaves about 700 dp. */
    @Test
    fun everyKeyIsWideEnoughForAFinger() {
        rows.forEach { row ->
            val unit = 700 / row.sumOf { it.width.toDouble() }
            row.forEach { assertTrue(it.width * unit >= 48, "$it") }
        }
    }

    @Test
    fun allTheLettersAreEquallyWide() {
        val shares = (1..3).flatMap { row ->
            val whole = rows[row].sumOf { it.width.toDouble() }
            rows[row].filter { it is Plain && it.usage in Keys.A..Keys.Z }.map { it.width / whole }
        }
        assertEquals(1, shares.distinct().size)
    }

    @Test
    fun theUpArrowIsAboveTheDownArrow() {
        fun placeOf(usage: Int): Pair<Float, Float> {
            val row = rows.single { row -> row.any { it is Plain && it.usage == usage } }
            val index = row.indexOfFirst { it is Plain && it.usage == usage }
            val whole = row.map { it.width }.sum()
            return row.take(index).map { it.width }.sum() / whole to row[index].width / whole
        }
        assertEquals(placeOf(Keys.DOWN_ARROW), placeOf(Keys.UP_ARROW))
    }
}
