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
    fun aFinishedParagraphNeedsNoMark() {
        assertEquals("", part.next("Заглавие", last = false))
        assertEquals("Заглавие", part.next("Заглавие\nТекст", last = false))
    }
}
