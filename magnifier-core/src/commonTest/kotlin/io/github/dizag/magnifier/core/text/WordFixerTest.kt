package io.github.dizag.magnifier.core.text

import kotlin.test.Test
import kotlin.test.assertEquals

class WordFixerTest {
    private val listed = setOf("ъгъл", "синьо", "на", "лекарство")
    private val fixer = WordFixer { it in listed }

    private fun fix(word: String) = fixer.fix(word)

    @Test
    fun softSignThatBulgarianCannotHaveBecomesTheHardVowel() {
        assertEquals("ъгъл", fix("ьгьл"))
        assertEquals("ъгъл", fix("ыгыл"))
        assertEquals("синьо", fix("синьо"))
    }

    @Test
    fun softSignStaysOnlyBetweenConsonantAndO() {
        val unlisted = WordFixer { false }
        assertEquals("шофьор", unlisted.fix("шофьор"))
        assertEquals("аъо", unlisted.fix("аьо"))
        assertEquals("мъж", unlisted.fix("мьж"))
    }

    @Test
    fun unknownWordOneConfusionAwayIsCorrected() {
        assertEquals("лекарство", fix("лекаротво"))
        assertEquals("лекарство", fix("лекаретво"))
        assertEquals("синьо", fix("сипьо"))
        assertEquals("на", fix("иа"))
        assertEquals("ъгъл", fix("ьтьл"))
        assertEquals("на", fix("па"))
    }

    @Test
    fun paBecomesNaEvenWhenPaIsListed() {
        assertEquals("на", WordFixer { it == "на" || it == "па" }.fix("па"))
        assertEquals("па", WordFixer { it == "па" }.fix("па"))
    }

    @Test
    fun listedWordStaysThoughAnotherIsOneConfusionAway() {
        assertEquals("тол", WordFixer { it == "тол" || it == "гол" }.fix("тол"))
    }

    @Test
    fun wordWithTwoPossibleCorrectionsStays() {
        assertEquals("пон", WordFixer { it == "нон" || it == "поп" }.fix("пон"))
    }

    @Test
    fun withoutWordsOnlyTheHardVowelIsRestored() {
        val unlisted = WordFixer { false }
        assertEquals("ъгъл", unlisted.fix("ьгьл"))
        assertEquals("па", unlisted.fix("па"))
    }

    @Test
    fun dosesAndNamesAreNeverChanged() {
        listOf("0,5", "5mg", "АСПИРИН", "Аспирип", "mg", "B12", "Мьж", "мьж5", "мьжx", "Па")
            .forEach { assertEquals(it, fix(it)) }
    }
}
