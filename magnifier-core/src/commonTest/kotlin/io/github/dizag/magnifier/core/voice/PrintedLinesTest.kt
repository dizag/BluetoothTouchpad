package io.github.dizag.magnifier.core.voice

import io.github.dizag.magnifier.core.text.PageCleaner
import io.github.dizag.magnifier.core.text.PageLine
import io.github.dizag.magnifier.core.text.WordFixer
import kotlin.test.Test
import kotlin.test.assertEquals

/** From the lines of a printed page, as far from each other as in a list, to what is heard of them. */
class PrintedLinesTest {
    private val cleaner = PageCleaner(WordFixer { false }, BreaksBetweenAmounts)

    private fun textOf(vararg lines: String): String = cleaner.clean(
        lines.mapIndexed { index, text ->
            PageLine(text, confidence = 0.95f, left = 0f, top = index * 25f, right = 400f, bottom = index * 25f + 20f)
        },
    ).text

    /** What is heard of the lines is on as many lines. */
    private fun assertApart(vararg expected: Pair<List<String>, List<String>>) = expected.forEach { (lines, said) ->
        assertSaid(textOf(*lines.toTypedArray()) to said.joinToString("\n"))
    }

    private fun assertBreakStays(vararg pages: List<String>) =
        pages.forEach { assertEquals(it.joinToString("\n"), textOf(*it.toTypedArray())) }

    private fun assertJoined(vararg pages: List<String>) =
        pages.forEach { assertEquals(it.joinToString(" "), textOf(*it.toTypedArray())) }

    @Test
    fun twoAmountsOneUnderTheOtherAreNotOne() = assertApart(
        listOf("Порции: 4", "250 г масло") to listOf("Порции: четири", "двеста и педесет грама масло"),
        listOf("Яйца 2", "½ ч.л. сол") to listOf("Яйца две", "половин чаена лъжица сол"),
        listOf("Яйца 2", "1/2 ч.л. сол") to listOf("Яйца две", "половин чаена лъжица сол"),
        listOf("Яйца 2", "и ½ ч.л. сол") to listOf("Яйца две", "и половин чаена лъжица сол"),
    )

    @Test
    fun aMarkAtTheBreakDoesNotMakeOneAmountOfTwo() = assertBreakStays(
        listOf("Яйца 2", "- 3 с.л. олио"), listOf("Яйца 2 -", "3 с.л. олио"), listOf("Яйца 2", "– 3 с.л. олио"),
        listOf("Яйца 2,", "5 домата"), listOf("Стъпка 2.", "500 г брашно"), listOf("Яйца 2 x", "250 г масло"),
        listOf("Яйца 2", "× 250 г масло"), listOf("Яйца 2 х", "250 г масло"), listOf("Яйца 2 *", "250 г масло"),
        listOf("Яйца 1/", "2 домата"), listOf("Яйца 1", "/2 домата"), listOf("Яйца 2 и", "½ ч.л. сол"),
        listOf("Яйца 2", "• 250 г масло"), listOf("Eggs 2", "½ tsp salt"), listOf("Œufs : 4", "250 g de beurre"),
        listOf("Sel 2", "Œufs 3"), listOf("Œufs 3", "Échalotes 2"),
        listOf("от 5-", "10 минути"),
    )

    @Test
    fun aNumberIsNotOfTheUnitWithWhichANewEntryBegins() = assertApart(
        listOf("Порции: 4", "С.л. олио") to listOf("Порции: четири", "Супена лъжица олио"),
        listOf("Порции: 4", "Мин. време: 10 ч.") to listOf("Порции: четири", "Мин. време: десет часа"),
    )

    @Test
    fun anAmountThatGoesOnWithItsUnitIsStillJoined() {
        assertJoined(listOf("Добавете 250", "г брашно"), listOf("Загрейте до 180", "°C за час"))
        assertSaid(textOf("Добавете 250", "г брашно") to "Добавете двеста и педесет грама брашно")
    }

    @Test
    fun proseIsStillJoined() = assertJoined(
        listOf("Разбийте яйцата със захарта", "и добавете маслото."), listOf("Сложете 2 яйца", "и 3 с.л. захар"),
        listOf("Печете 40 минути на", "180 градуса"), listOf("Mix 250 g of flour", "with 2 eggs"),
        listOf("Оставете за 2 или", "3 часа"), listOf("Добавете 2", "домата"),
    )
}
