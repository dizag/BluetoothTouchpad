package io.github.dizag.magnifier.core.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class VoiceDictionariesTest {
    private val files = mapOf(
        "acronyms.tsv" to listOf("БДС\tбедесе", "АА\tа а̀"),
        "number-stress.tsv" to listOf("единайсет\t2"),
        "latin-words.tsv" to listOf("mix\tмикс\tмикс"),
        "stress-pieces.txt" to listOf("[UNK]", "", "##та"),
        "symbols.txt" to listOf("$", " ", "\""),
    )

    @Test
    fun theFilesBecomeTheDictionaries() {
        val data = voiceData(files::getValue)
        assertEquals(mapOf("БДС" to "бедесе", "АА" to "а а̀"), data.acronyms)
        assertEquals(mapOf("единайсет" to 2), data.numberStress)
        assertEquals(mapOf("mix" to "микс\tмикс"), data.latinWords)
        assertEquals(listOf("[UNK]", "", "##та"), data.stressPieces)
        assertEquals(listOf("$", " ", "\""), data.symbols)
    }
}
