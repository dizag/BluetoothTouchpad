package io.github.dizag.magnifier.core.text

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PageCleanerTest {
    private val cleaner = PageCleaner(WordFixer { it == "на" || it == "ъгъл" })
    private var nextTop = 0f

    private fun lineAt(top: Float, text: String, confidence: Float = 0.95f) =
        PageLine(text, confidence, left = 0f, top = top, right = 400f, bottom = top + 20f)

    private fun line(text: String, confidence: Float = 0.95f) =
        lineAt(nextTop, text, confidence).also { nextTop += 25f }

    /** Leaves a blank space before the lines made after it. */
    private fun gap(): PageLine? = null.also { nextTop += 30f }

    private fun lineAfterGap(text: String): PageLine {
        gap()
        return line(text)
    }

    private fun clean(vararg lines: PageLine?) = cleaner.clean(lines.filterNotNull())

    @Test
    fun joinsAWordSplitAtTheEndOfALine() {
        assertEquals("две таблетки дневно", clean(line("две таб-"), line("летки дневно")).text)
    }

    @Test
    fun keepsHyphenInsideALineAndBeforeACapitalOrDigit() {
        assertEquals("по-добре", clean(line("по-добре")).text)
        assertEquals("София- Варна", clean(line("София-"), line("Варна")).text)
        assertEquals("от 5- 10", clean(line("от 5-"), line("10")).text)
        assertEquals("сутрин - вечер", clean(line("сутрин -"), line("вечер")).text)
    }

    @Test
    fun aLargeGapStartsAParagraph() {
        val page = clean(line("Първи."), gap(), line("Втори."))
        assertEquals(listOf("Първи.", "Втори."), page.paragraphs)
        assertEquals("Първи.\nВтори.", page.text)
    }

    @Test
    fun aNewColumnIsNotAGap() {
        val page = clean(lineAt(top = 900f, "края на"), lineAt(top = 10f, "колоната"))
        assertEquals(1, page.paragraphs.size)
    }

    @Test
    fun dropsDoubtfulAndBlankLines() {
        assertTrue(clean(line("шум", confidence = 0.49f), line("  ")).isEmpty)
        assertEquals("ясно", clean(line("ясно", confidence = 0.5f)).text)
    }

    @Test
    fun fixesWordsAndLeavesTheMarks() {
        assertEquals("(на) „ъгъл“,  5mg.", clean(line("(па) „ьгьл“,  5mg.")).text)
    }

    @Test
    fun neverFixesAPartOfAHyphenatedName() {
        assertEquals("Но-па", clean(line("Но-па")).text)
    }

    @Test
    fun whatWasGivenOutStaysWhenMoreLinesArrive() {
        val lines = listOf(
            line("Приемайте по една таб-"),
            line("летка. Не дьвчете, а гьл-"),
            line("тайте па цяло."),
            line("шум", confidence = 0.2f),
            line("Дозата е 2.5 mg и 0,5 mg."),
            lineAfterGap("Съхранение"),
            lineAfterGap("Пазете па сухо мяс-"),
            line("то. Далеч от де-"),
            line("ца. Годен до: вж."),
            line("опаковката"),
        )
        val all = cleaner.clean(lines).text
        val spoken = SpokenPart()
        val given = mutableListOf<String>()

        for (count in 1..lines.size) {
            val soFar = cleaner.clean(lines.take(count)).text
            given += spoken.next(soFar, last = count == lines.size)
            var from = 0
            given.filter { it.isNotEmpty() }.forEach {
                assertEquals(from, all.indexOf(it, from), "after $count lines: $it")
                from += it.length
                while (from < all.length && all[from].isWhitespace()) from++
            }
        }
        assertEquals(all.filterNot { it.isWhitespace() }, given.joinToString("").filterNot { it.isWhitespace() })
    }
}
