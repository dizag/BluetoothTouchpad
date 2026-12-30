package io.github.dizag.magnifier.core.text

import kotlin.test.Test
import kotlin.test.assertEquals

class SpokenPartTest {
    private val part = SpokenPart()

    @Test
    fun givesEachCompleteSentenceOnce() {
        assertEquals("Първо изречение.", part.next("Първо изречение. Второ из", last = false))
        assertEquals("", part.next("Първо изречение. Второ изречение", last = false))
        assertEquals(
            "Второ изречение без точка",
            part.next("Първо изречение. Второ изречение без точка", last = true),
        )
        assertEquals("", part.next("Първо изречение. Второ изречение без точка", last = true))
    }

    @Test
    fun aMarkAtTheVeryEndWaitsForMoreText() {
        assertEquals("", part.next("Вземете 0,5 mg.", last = false))
        assertEquals("Вземете 0,5 mg.", part.next("Вземете 0,5 mg. Дневно", last = false))
    }

    @Test
    fun aMarkInsideANumberDoesNotEndASentence() {
        assertEquals("", part.next("Вземете 2.5 ml и 0,5 ml", last = false))
    }

    @Test
    fun closingMarksBelongToTheSentence() {
        assertEquals("Пише „Стоп!“ (виж долу.)", part.next("Пише „Стоп!“ (виж долу.) После", last = false))
    }

    @Test
    fun aClosingGuillemetAfterASpaceStaysWithItsSentence() {
        for (space in listOf(" ", "\u00A0", "\u202F")) {
            val whole = "«${space}Stop$space!$space» dit-il."
            assertEquals("«${space}Stop$space!$space»", SpokenPart().next(whole, last = false))
        }
    }

    @Test
    fun theEndWaitsForAGuillemetThatHasNothingAfterIt() {
        for (space in listOf(" ", "\u00A0", "\u202F")) {
            val part = SpokenPart()
            assertEquals("", part.next("« Stop$space!", last = false))
            assertEquals("", part.next("« Stop$space!$space»", last = false))
            assertEquals("« Stop$space!$space»", part.next("« Stop$space!$space» dit-il", last = false))
            assertEquals("dit-il", part.next("« Stop$space!$space» dit-il", last = true))
        }
    }

    @Test
    fun aFullStopBeforeADigitDoesNotEndASentence() {
        assertEquals("", part.next("Дневно макс. 4 г", last = false))
        assertEquals("", part.next("Дневно (макс.) 4 г", last = false))
    }

    @Test
    fun otherMarksEndASentenceBeforeADigit() {
        for (mark in listOf("!", "?", "…")) {
            assertEquals("Колко$mark", SpokenPart().next("Колко$mark 4 г", last = false))
        }
    }

    @Test
    fun aParagraphEndsBeforeADigitToo() {
        assertEquals("Вж. т.", part.next("Вж. т.\n4 г", last = false))
    }

    @Test
    fun aFinishedParagraphNeedsNoMark() {
        assertEquals("", part.next("Заглавие", last = false))
        assertEquals("Заглавие", part.next("Заглавие\nТекст", last = false))
    }

    @Test
    fun marksAtTheEndWaitForMoreTextOrTheLastPart() {
        assertEquals("Mix well.", part.next("Mix well. [...]", last = false))
        assertEquals("", part.next("Mix well. [...]\n[...]", last = false))
        assertEquals("[...]\n[...]", part.next("Mix well. [...]\n[...]", last = true))
    }

    @Test
    fun theLineAboveMarksIsNotHeldBack() {
        assertEquals("Eggs 2", part.next("Eggs 2 [...]\n[...]", last = false))
        assertEquals("[...] 250 g butter.", part.next("Eggs 2 [...] 250 g butter. Mix", last = false))
    }
}
