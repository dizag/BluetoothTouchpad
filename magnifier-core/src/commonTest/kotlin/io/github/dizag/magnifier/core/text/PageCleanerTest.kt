package io.github.dizag.magnifier.core.text

import io.github.dizag.magnifier.core.voice.BreaksBetweenAmounts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PageCleanerTest {
    private val cleaner = PageCleaner(WordFixer { it == "на" || it == "ъгъл" }, BreaksBetweenAmounts)
    private var nextTop = 0f

    private fun lineAt(top: Float, text: String, confidence: Float = 0.95f) =
        PageLine(text, confidence, left = 0f, top = top, right = 400f, bottom = top + 20f)

    /** The next line down the page, [spaceAbove] further than lines of one paragraph are. */
    private fun line(text: String, confidence: Float = 0.95f, spaceAbove: Float = 0f): PageLine {
        nextTop += spaceAbove
        return lineAt(nextTop, text, confidence).also { nextTop += 25f }
    }

    /** A box recognised too poorly to give text, of any size. */
    private fun unsure(top: Float, bottom: Float) =
        PageLine("шум", confidence = 0.2f, left = 0f, top = top, right = 400f, bottom = bottom)

    /** The paragraphs of two lines of ordinary height with unsure boxes between them. */
    private fun around(secondTop: Float, vararg dropped: PageLine) =
        pageAround(secondTop, *dropped).paragraphs

    private fun pageAround(secondTop: Float, vararg dropped: PageLine) =
        clean(lineAt(top = 0f, "Първи"), *dropped, lineAt(secondTop, "втори"))

    private fun clean(vararg lines: PageLine) = cleaner.clean(lines.toList())

    @Test
    fun joinsAWordSplitAtTheEndOfALine() {
        assertEquals("две таблетки дневно", clean(line("две таб-"), line("летки дневно")).text)
    }

    @Test
    fun keepsHyphenInsideALineAndBeforeACapital() {
        assertEquals("по-добре", clean(line("по-добре")).text)
        assertEquals("София- Варна", clean(line("София-"), line("Варна")).text)
        assertEquals("сутрин - вечер", clean(line("сутрин -"), line("вечер")).text)
    }

    @Test
    fun aLineThatIsToStayApartIsAParagraph() {
        assertEquals(listOf("Порции: 4", "250 г масло"), clean(line("Порции: 4"), line("250 г масло")).paragraphs)
    }

    @Test
    fun aLargeGapStartsAParagraph() {
        val page = clean(line("Първи."), line("Втори.", spaceAbove = 30f))
        assertEquals(listOf("Първи.", "Втори."), page.paragraphs)
        assertEquals("Първи.\nВтори.", page.text)
    }

    @Test
    fun aParagraphStartsOnlyOverFourFifthsOfALine() {
        fun paragraphs(secondTop: Float) =
            clean(lineAt(top = 0f, "едно"), lineAt(secondTop, "две")).paragraphs.size

        assertEquals(1, paragraphs(secondTop = 35.9f))
        assertEquals(2, paragraphs(secondTop = 36.1f))
    }

    @Test
    fun aDroppedLineLeavesAMarkInItsPlace() {
        val page = clean(line("Сложете"), line("шум", confidence = 0.2f), line("две яйца."))
        assertEquals(PageText(listOf("Сложете [...] две яйца."), linesLeftOut = 1), page)
    }

    @Test
    fun aDroppedFirstOrLastLineIsMarkedToo() {
        val page = clean(unsure(0f, 20f), lineAt(top = 25f, "две яйца"), unsure(50f, 70f))
        assertEquals(PageText(listOf("[...] две яйца [...]"), linesLeftOut = 2), page)
        val apart = clean(unsure(0f, 20f), lineAt(top = 60f, "две яйца"), unsure(100f, 120f))
        assertEquals(PageText(listOf("[...]", "две яйца", "[...]"), linesLeftOut = 2), apart)
    }

    @Test
    fun aLineInWhichNothingIsReadIsMarked() {
        val page = clean(line("Яйца 2"), line("  "), line("250 г масло"))
        assertEquals(PageText(listOf("Яйца 2 [...] 250 г масло"), linesLeftOut = 1), page)
    }

    @Test
    fun aLargeGapBeforeOrAfterADroppedLineStillStartsAParagraph() {
        val before = clean(line("Първи"), line("шум", confidence = 0.2f, spaceAbove = 30f), line("втори"))
        val after = clean(line("Първи"), line("шум", confidence = 0.2f), line("втори", spaceAbove = 30f))
        assertEquals(listOf("Първи", "[...] втори"), before.paragraphs)
        assertEquals(listOf("Първи [...]", "втори"), after.paragraphs)
    }

    @Test
    fun aSpeckInsideTheLineAboveSplitsNothing() {
        assertEquals(listOf("Първи втори"), around(secondTop = 25f, unsure(5f, 10f)))
        assertEquals(listOf("Първи втори"), around(secondTop = 25f, unsure(0f, 5f)))
    }

    @Test
    fun aSpeckInARealGapDoesNotHideIt() {
        assertEquals(listOf("Първи", "втори"), around(secondTop = 60f, unsure(36f, 45f)))
    }

    @Test
    fun aSpeckOrABlotIsNotALineLeftOut() {
        assertEquals(0, pageAround(secondTop = 25f, unsure(5f, 10f), unsure(0f, 60f)).linesLeftOut)
        assertEquals(0, clean(unsure(0f, 5f), lineAt(top = 10f, "две яйца")).linesLeftOut)
    }

    @Test
    fun aTallDroppedBoxDoesNotHideARealGap() {
        assertEquals(listOf("Първи", "втори"), around(secondTop = 60f, unsure(20f, 100f)))
    }

    @Test
    fun droppedLinesInARowHaveOneMarkAndAreCounted() {
        val page = pageAround(secondTop = 75f, unsure(25f, 45f), unsure(50f, 70f))
        assertEquals(PageText(listOf("Първи [...] втори"), linesLeftOut = 2), page)
    }

    @Test
    fun aWordWhoseOtherHalfWasDroppedIsLeftCut() {
        val page = clean(line("две таб-"), line("шум", confidence = 0.2f), line("дневно"))
        assertEquals("две таб- [...] дневно", page.text)
    }

    @Test
    fun aSpeckBetweenTheHalvesOfAWordDoesNotKeepThemApart() {
        for (speck in listOf(unsure(5f, 10f), unsure(20f, 100f))) {
            val page = clean(lineAt(top = 0f, "две таб-"), speck, lineAt(top = 25f, "летки"))
            assertEquals("две таблетки", page.text)
        }
    }

    @Test
    fun aCutWordIsNotCorrected() {
        assertEquals("па- [...] дневно", clean(line("па-"), line("шум", confidence = 0.2f), line("дневно")).text)
    }

    @Test
    fun aNewColumnIsNotAGap() {
        val page = clean(lineAt(top = 900f, "края на"), lineAt(top = 10f, "колоната"))
        assertEquals(1, page.paragraphs.size)
    }

    @Test
    fun aPageWithNoSureLineHasNoText() {
        assertEquals(PageText(emptyList()), clean(line("шум", confidence = 0.49f), line("  ")))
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
            unsure(top = 5f, bottom = 10f),
            line("летка. Не дьвчете, а гьл-"),
            line("тайте па цяло."),
            line("шум", confidence = 0.2f),
            line("Дозата е 2.5 mg и 0,5 mg."),
            line("Съхранение", spaceAbove = 30f),
            line("Пазете па сухо мяс-", spaceAbove = 30f),
            line("то. Далеч от де-"),
            line("шум", confidence = 0.2f),
            line("ца. Годен до: вж."),
            line("шум", confidence = 0.2f),
            line("опаковката"),
            line("шум", confidence = 0.2f),
            line("Производител", spaceAbove = 30f),
        )
        val all = cleaner.clean(lines).text
        assertTrue("една таблетка." in all)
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
