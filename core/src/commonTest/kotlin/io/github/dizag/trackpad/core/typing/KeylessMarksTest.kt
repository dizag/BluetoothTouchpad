package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.layout.LayoutId
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import kotlin.test.Test
import kotlin.test.assertEquals

class KeylessMarksTest {
    private fun keysOf(layout: LayoutId) = KeysOfProfile {
        ComputerProfile(HostId("01"), "PC", HostOs.WINDOWS, layout = layout, switch = LanguageSwitch.Manual)
    }

    private val bds = keysOf(LayoutId.BDS)
    private val phonetic = keysOf(LayoutId.PHONETIC_TRADITIONAL)

    /** What of [text] appears on a computer with [keys] and what is reported as skipped. */
    private fun assertTyped(expected: String, text: String, skipped: String = "", keys: ComputerKeys = bds) {
        val (typed, left) = piecesOf(text.withKeyedMarks(keys))
            .flatMap { piece -> piece.text.map { it to (it == '\n' || keys.has(it, piece.language)) } }
            .partition { (_, hasKey) -> hasKey }
        fun List<Pair<Char, Boolean>>.text() = joinToString("") { (char, _) -> char.toString() }
        assertEquals(expected to skipped, typed.text() to left.text(), text)
    }

    @Test
    fun bracketsBecomeCommas() {
        assertTyped("1, 200 г, масло", "1 (200 г) масло")
        assertTyped("1, 200 г, масло", "1(200 г)масло")
        assertTyped("1, 200 г, масло", "1 [200 г] масло")
        assertTyped("2 яйца, 100 г, и сол", "2 яйца ( 100 г ) и сол")
        assertTyped("Масло, меко, 200 г", "Масло (меко) (200 г)")
    }

    @Test
    fun noCommaStandsAtTheStartOrTheEndOfALine() {
        assertTyped("200 г, масло\nсол", "(200 г) масло\n(сол)")
        assertTyped("масло, 200 г\nсол", "масло (200 г)\nсол")
    }

    @Test
    fun noCommaStandsNextToAnotherMark() {
        assertTyped("масло, 200 г.", "масло (200 г).")
        assertTyped("масло, 200 г, сол", "масло, (200 г), сол")
        assertTyped("масло: 200 г; сол", "масло: (200 г); сол")
        assertTyped("масло, 200 г - меко", "масло (200 г) - меко")
    }

    /** The full stop of a short word is followed by a comma, that of a sentence is not. */
    @Test
    fun aFullStopBeforeABracketPartsTooIfItEndsASentence() {
        assertTyped("1 к.ч., 200 г, брашно", "1 к.ч. (200 г) брашно")
        assertTyped("Сол, 2 с.л., на вкус", "Сол (2 с.л.) на вкус")
        assertTyped("Разбийте. Около 5 мин. Сервирайте.", "Разбийте. (Около 5 мин.) Сервирайте.")
        assertTyped("1. 200 г, масло", "1.(200 г) масло")
    }

    @Test
    fun aStarBetweenAmountsIsATimesSign() {
        assertTyped("2 х 200 г", "2 * 200 г")
        assertTyped("2х200 г", "2*200 г")
        assertTyped("200 г х 3", "200 г * 3")
        assertTyped("2 х 100 г", "2 * 100 г")
        assertTyped("2х100 г", "2*100 г")
        assertTyped("Масло 200 г", "Масло* 200 г", skipped = "*")
    }

    @Test
    fun theStarOfAFootnoteIsSkippedAndTold() {
        assertTyped("200 г", "200 г*", skipped = "*")
        assertTyped("200 г", "*200 г", skipped = "*")
        assertTyped("Захар 200 г 3 яйца", "Захар 200 г* 3 яйца", skipped = "*")
        assertTyped("Захар 200 г 3 яйца", "Захар 200 г *3 яйца", skipped = "*")
        assertTyped("3 домата 2 лука", "3 домата* 2 лука", skipped = "*")
        assertTyped("3 домата 2 лука", "3 домата * 2 лука", skipped = "*")
        assertTyped("Варете 10 мин. 2 яйца", "Варете 10 мин.* 2 яйца", skipped = "*")
        assertTyped("Яйца 2, 250 г масло", "Яйца 2* 250 г масло", skipped = "*")
    }

    @Test
    fun onlyTheApostropheOfTheThousandsIsASpace() {
        assertTyped("1 200 000 г", "1'200'000 г")
        assertTyped("Печете 15, 200 г масло", "Печете 15' 200 г масло", skipped = "'")
        assertTyped("Печете 15, 200 г масло", "Печете 15’ 200 г масло", skipped = "’")
        assertTyped("15, 20 мин.", "15'20 мин.", skipped = "'")
    }

    @Test
    fun aRangeWithItsEndInBracketsIsOneAmount() {
        assertTyped("5-6 яйца", "5(-6) яйца")
        assertTyped("5 -6 яйца", "5 (-6) яйца")
        assertTyped("5 - 6 яйца", "5 (- 6) яйца")
        assertTyped("5-6 яйца", "5(-6)яйца")
        assertTyped("5-6, 200 г масло", "5(-6) 200 г масло")
        assertTyped("180, 200-220, градуса", "180 (200-220) градуса")
    }

    @Test
    fun noLostMarkJoinsTwoAmounts() {
        assertTyped("2-3 с.л.", "2~3 с.л.")
        assertTyped("1 200 г", "1'200 г")
        for (mark in listOf("•", "·", "|", "&", "_", "\\", "<", ">", "°", "^", "@", "#", "🍯")) {
            assertTyped("Яйца 2, 250 г масло", "Яйца 2 $mark 250 г масло", skipped = mark)
            assertTyped("Яйца 2, 250 г масло", "Яйца 2${mark}250 г масло", skipped = mark)
        }
        assertTyped("180, 350 г", "180° (350 г)", skipped = "°")
        assertTyped("2, 3", "2•3", skipped = "•")
        assertTyped("Nutella 2, 3 г", "Nutella 2•3 г", skipped = "•")
    }

    @Test
    fun aMarkThatPartsNoAmountsIsOnlySkipped() {
        assertTyped("сол захар", "сол • захар", skipped = "•")
        assertTyped("180 C", "180° C", skipped = "°")
        assertTyped("Яйца 2\n 3 домата", "Яйца 2\n• 3 домата", skipped = "•")
    }

    @Test
    fun thePlaceOfLinesLeftOutIsShownByItsDots() {
        for (keys in listOf(bds, phonetic)) {
            assertTyped("Яйца 2 ... 250 г масло", "Яйца 2 [...] 250 г масло", keys = keys)
            assertTyped("...\nсол, 5 г ...", "[...]\nсол, 5 г [...]", keys = keys)
        }
    }

    @Test
    fun whatHasAKeyStays() {
        assertTyped("1 (200 г) масло, 2 * 3", "1 (200 г) масло, 2 * 3", keys = phonetic)
        assertTyped("1 (200 g) butter, 2 * 3 [...] ~", "1 (200 g) butter, 2 * 3 [...] ~")
    }

    /** A bracket belongs to the piece of the word before it. */
    @Test
    fun aMarkIsMadeForTheLanguageItIsTypedIn() {
        assertTyped("Nutella (200 г, мед", "Nutella (200 г) мед")
    }
}
