package io.github.dizag.magnifier.core.ocr

import io.github.dizag.magnifier.core.text.PageLine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PageRecogniserTest {
    private val detection = FakeDetection()
    private val cyrillic = FakeReading(List(30) { "Ред $it" })
    private val latin = FakeReading(List(30) { "Ligne $it" })
    private var latinOpened = 0

    /** The Cyrillic model as it reads a page in Latin letters. */
    private val astray = FakeReading(List(30) { "Ligne? $it" })

    private val parts = mutableListOf<List<PageLine>>()
    private val lasts = mutableListOf<Boolean>()
    private val texts get() = parts.flatten().map { it.text }

    private fun read(vararg photos: Picture, first: FakeReading = cyrillic, wanted: () -> Boolean = { true }) =
        PageRecogniser(detection, first.reader, latin = { latinOpened++; latin.reader }, OneByOne)
            .read(photos.toList(), wanted) { lines, last ->
                parts.add(lines)
                lasts.add(last)
            }

    /** Lines under one another with the texts [first], [first] + 1 and so on. */
    private fun page(lines: Int, percent: Int = 90, first: Int = 0) = pageOf(
        640, 640,
        List(lines) { Print(straight(320f, 40f + it * 60, 400f, 16f), text = first + it, percent) },
    )

    @Test
    fun partsAreThreeLinesAndThenSix() {
        read(page(10))
        assertEquals(listOf(3, 6, 1), parts.map { it.size })
        assertEquals(listOf(false, false, true), lasts)
        assertEquals(List(10) { "Ред $it" }, texts)
    }

    @Test
    fun aPageOfThreeLinesIsOnePart() {
        read(page(3))
        assertEquals(listOf(3), parts.map { it.size })
        assertEquals(listOf(true), lasts)
    }

    @Test
    fun anEmptyPageIsOneEmptyPart() {
        read(page(0))
        assertEquals(listOf(emptyList()), parts)
        assertEquals(listOf(true), lasts)
        assertEquals(0, latinOpened)
        assertEquals(1, detection.runs)
    }

    @Test
    fun cyrillicKeepsLatinUnopenedAndReadsEachLineOnce() {
        read(page(8))
        assertEquals(0, latinOpened)
        assertEquals(List(8) { "Ред $it" }, cyrillic.read.sorted())
        assertEquals(1, detection.runs)
    }

    @Test
    fun latinLettersOpenLatinOnceAndTheProbeIsReadAgain() {
        read(page(8), first = astray)
        assertEquals(1, latinOpened)
        assertEquals(3, astray.read.size)
        assertEquals(List(8) { "Ligne $it" }, texts)
        assertEquals(List(8) { "Ligne $it" }, latin.read)
    }

    @Test
    fun theThreeLongestLinesAreReadFirst() {
        val lengths = listOf(350f, 450f, 360f, 500f, 400f)
        read(
            pageOf(640, 640, lengths.mapIndexed { index, length ->
                Print(straight(320f, 40f + index * 60, length, 16f), text = index, percent = 90)
            }),
            first = astray,
        )
        assertEquals(listOf("Ligne? 3", "Ligne? 1", "Ligne? 4"), astray.read)
    }

    @Test
    fun aPageOnItsSideOrHeadIsTurned() {
        for (turn in 1..3) {
            parts.clear()
            detection.runs = 0
            read(page(5).turned(turn))
            assertEquals(List(5) { "Ред $it" }, texts, "turned by $turn")
            assertEquals(1 + 4 - turn, detection.runs)
        }
    }

    @Test
    fun ofWeakTurnsTheBestIsUsed() {
        read(page(4, percent = 60).turned(2))
        assertEquals(4, detection.runs)
        assertEquals(List(4) { "Ред $it" }, texts)
    }

    @Test
    fun theSecondPhotoWinsOnlyIfItIsSurer() {
        read(page(4, percent = 85), page(4, percent = 95, first = 10))
        assertEquals(List(4) { "Ред ${10 + it}" }, texts)

        for (percent in listOf(85, 90)) {
            parts.clear()
            read(page(4, percent = 90), page(4, percent, first = 10))
            assertEquals(List(4) { "Ред $it" }, texts)
        }
    }

    @Test
    fun onceUnwantedNothingIsRunOrGiven() {
        fun asks(): Int {
            var asks = 0
            read(page(10), wanted = { asks++; true })
            return asks
        }
        fun work() = detection.runs + cyrillic.read.size + parts.size
        val all = asks()
        val allWork = work()

        val done = (0 until all).map { allowed ->
            val before = work()
            var left = allowed
            var workWhenRefused = -1
            read(page(10), wanted = {
                (left-- > 0).also { if (!it) workWhenRefused = work() }
            })
            assertEquals(workWhenRefused, work(), "after $allowed times")
            work() - before
        }
        assertEquals(0, done.first())
        assertEquals(done.sorted(), done)
        assertTrue(done.last() < allWork)
    }

    @Test
    fun whatBecomesUnwantedWhileItIsReadIsNotGiven() {
        read(page(10), wanted = { cyrillic.read.size < 5 })
        assertEquals(listOf(List(3) { "Ред $it" }), parts.map { part -> part.map { it.text } })
    }

    @Test
    fun latinIsNotOpenedForAPageThatIsNoLongerWanted() {
        read(page(4), first = astray, wanted = { astray.read.isEmpty() })
        assertEquals(0, latinOpened)
    }

    @Test
    fun aRefusalIsNotAskedAgain() {
        var refused = 0
        read(page(10), page(10), wanted = { refused++; false })
        assertEquals(1, refused)
    }

    @Test
    fun placesAreThoseOfTheTurnedFullSizePicture() {
        val line = straight(1000f, 400f, 1200f, 40f)
        val page = pageOf(3200, 1600, listOf(Print(line, text = 5, percent = 90)))
        read(page.turned(3))
        val found = parts.single().single()
        assertEquals("Ред 5", found.text)
        assertEquals(0.9f, found.confidence, 0.01f)
        // Grown on each side by 1200 * 40 * 1.5 / (2 * (1200 + 40)).
        assertEquals(400f - 29f, found.left, 3f)
        assertEquals(1600f + 29f, found.right, 3f)
        assertEquals(380f - 29f, found.top, 3f)
        assertEquals(420f + 29f, found.bottom, 3f)
    }

    @Test
    fun aSlantedLineIsAsHighAsItsText() {
        val slanted = Print(straight(320f, 300f, 500f, 16f, radians(6)), text = 1, percent = 90)
        read(pageOf(640, 640, listOf(slanted)))
        val found = parts.single().single()
        assertEquals(16f + 2 * 11.6f, found.bottom - found.top, 3f)
        assertEquals(300f - 250f * 0.1045f, (found.top + found.bottom) / 2, 3f)
    }

    @Test
    fun noPhotosAreRefused() {
        assertFailsWith<IllegalArgumentException> { read() }
    }

    @Test
    fun aFailureOfANetworkLeavesReadAndNoLastPartComes() {
        val failing = LineReader({ error("no memory") }, CtcDecoder(listOf("а")))
        assertFailsWith<IllegalStateException> {
            PageRecogniser(detection, astray.reader, latin = { failing }, OneByOne)
                .read(listOf(page(4)), wanted = { true }) { _, last -> lasts.add(last) }
        }
        assertEquals(emptyList(), lasts)
    }
}
