package io.github.dizag.magnifier.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class TextPiecesTest {
    @Test
    fun whatFitsIsOnePiece() {
        assertEquals(listOf("One. Two."), TextPieces.of("One. Two.", longest = 9))
    }

    @Test
    fun blankTextHasNoPieces() {
        assertEquals(emptyList(), TextPieces.of(" \n", longest = 9))
    }

    @Test
    fun asManySentencesAsFitGoTogether() {
        assertEquals(
            listOf("One. Two.", "Three is long.", "Four."),
            TextPieces.of("One. Two. Three is long. Four.", longest = 15),
        )
    }

    @Test
    fun aSentenceTooLongIsCutAtSpaces() {
        assertEquals(
            listOf("Go.", "Take one", "tablet", "daily."),
            TextPieces.of("Go. Take one tablet daily.", longest = 8),
        )
    }

    @Test
    fun aWordTooLongIsCutAnywhere() {
        assertEquals(listOf("abcd", "efgh", "ij k"), TextPieces.of("abcdefghij k", longest = 4))
    }

    @Test
    fun aCharacterOfTwoHalvesStaysWhole() {
        assertEquals(listOf("abc", "\uD83D\uDE00d"), TextPieces.of("abc\uD83D\uDE00d", longest = 4))
    }

    @Test
    fun nothingIsLost() {
        val text = "Take 2.5 ml daily! No more than max. 4 g.\n" +
            "Keep « away » from\u00A0children… Pneumonoultramicroscopic end"
        for (longest in 1..text.length) {
            val pieces = TextPieces.of(text, longest)
            assertEquals(text.filterNot { it.isWhitespace() }, pieces.joinToString("").filterNot { it.isWhitespace() })
            assertEquals(emptyList(), pieces.filter { it.length > longest || it.isBlank() })
        }
    }
}
