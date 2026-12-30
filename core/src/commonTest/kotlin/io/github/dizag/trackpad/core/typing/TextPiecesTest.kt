package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.profile.Language.BULGARIAN
import io.github.dizag.trackpad.core.profile.Language.OTHER
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TextPiecesTest {
    /** The pieces of [text], after checking that nothing is lost, doubled, empty or too long. */
    private fun pieces(text: String, longest: Int = 100): List<TextPiece> {
        val pieces = piecesOf(text, longest)
        assertEquals(text, pieces.joinToString("") { it.text })
        assertTrue(pieces.all { it.text.length in 1..longest })
        return pieces
    }

    private fun texts(text: String, longest: Int = 100) = pieces(text, longest).map { it.text }

    @Test
    fun eachPieceIsInOneAlphabet() = assertEquals(
        listOf(
            TextPiece("200 г ", BULGARIAN),
            TextPiece("Nutella ", OTHER),
            TextPiece("и мляко", BULGARIAN),
        ),
        pieces("200 г Nutella и мляко"),
    )

    /** The plain times sign is a Latin letter, so it is typed in the other language. */
    @Test
    fun thePlainTimesSignIsInAPieceOfTheOtherLanguage() = assertEquals(
        listOf(TextPiece("2 x 250 ", OTHER), TextPiece("г", BULGARIAN)),
        pieces("2 × 250 г".withPlainMarks()),
    )

    @Test
    fun whatIsNoLetterGoesWithTheLettersBeforeIt() = assertEquals(
        listOf(TextPiece("мляко: 1,5 %\n", BULGARIAN), TextPiece("crème, 20 %.", OTHER)),
        pieces("мляко: 1,5 %\ncrème, 20 %."),
    )

    @Test
    fun whatStandsBeforeTheFirstLetterGoesWithIt() {
        assertEquals(listOf(TextPiece("2 × ѝ", BULGARIAN)), pieces("2 × ѝ"))
        assertEquals(listOf(TextPiece("- 3 eggs", OTHER)), pieces("- 3 eggs"))
    }

    @Test
    fun aTextWithoutLettersIsNotBulgarian() =
        assertEquals(listOf(TextPiece("1/2 - 3\n", OTHER)), pieces("1/2 - 3\n"))

    @Test
    fun anEmptyTextHasNoPieces() = assertEquals(emptyList(), pieces(""))

    @Test
    fun aLongWordIsCutAtTheLongest() =
        assertEquals(listOf(100, 100, 50), texts("а".repeat(250)).map { it.length })

    @Test
    fun aLongLineIsCutAfterASpace() {
        val line = "брашно ".repeat(20)
        assertEquals(listOf("брашно ".repeat(14), "брашно ".repeat(6)), texts(line))
    }

    @Test
    fun aLongTextIsCutAfterALineBreak() =
        assertEquals(listOf("sel\n", "poivre"), texts("sel\npoivre", longest = 8))

    @Test
    fun aSpaceAtTheLongestStaysInThePiece() =
        assertEquals(listOf("abc ", "defg"), texts("abc defg", longest = 4))

    @Test
    fun aSurrogatePairIsNotCut() =
        assertEquals(listOf("abc", "😀de"), texts("abc😀de", longest = 4))

    @Test
    fun aLetterKeepsItsCombiningMark() =
        assertEquals(listOf("abc", "e\u0301fg"), texts("abce\u0301fg", longest = 4))

    /** Cannot be both short enough and whole: it stays whole. */
    @Test
    fun whatIsLongerThanAPieceStaysWhole() {
        assertEquals(listOf("😀", "a"), piecesOf("😀a", longest = 1).map { it.text })
        assertEquals(listOf("😀"), piecesOf("😀", longest = 1).map { it.text })
    }
}
