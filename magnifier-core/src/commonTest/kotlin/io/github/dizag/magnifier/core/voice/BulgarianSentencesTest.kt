package io.github.dizag.magnifier.core.voice

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BulgarianSentencesTest {
    private val data = VoiceData(
        acronyms = emptyMap(),
        numberStress = emptyMap(),
        latinWords = emptyMap(),
        stressPieces = listOf("[UNK]", "[CLS]", "[SEP]", "вода", "."),
        symbols = listOf("", " ", "a", "d", "ɔ", "v", "ˈ", "."),
    )
    private var asked = 0
    private val networkIds = mutableListOf<LongArray>()
    private val alignments = mutableListOf<FloatArray>()

    /** The second vowel is the best, and there is another as good after it. */
    private val stress = StressNetwork { batch ->
        asked++
        FloatArray(batch.wordCount * batch.vowelCount) { if (it % batch.vowelCount == 0) 0f else 1f }
    }
    private val sound = SoundNetwork { ids, align ->
        networkIds += ids
        alignments += align(FloatArray(ids.size) { 2f })
        FloatArray(1250) { if (it % 2 == 0) 0.5f else -0.5f }
    }

    private fun sentences(rewrite: (String) -> String = { it }) = BulgarianSentences(stress, sound, data, rewrite)

    @Test
    fun theStressModelChoosesTheFirstOfTheBestVowels() {
        assertEquals(listOf(SpeechPiece("Вода\u0300.", 0.65f)), sentences().pieces("Вода."))
        assertEquals(1, asked)
    }

    @Test
    fun theModelIsNotAskedWhenNothingIsUnknown() {
        assertEquals(listOf(SpeechPiece("Во\u0300да.", 0.65f)), sentences().pieces("Во\u0300да."))
        assertEquals(0, asked)
    }

    @Test
    fun aPieceBecomesSoundWithItsPause() {
        val wave = sentences().sound(SpeechPiece("вода\u0300.", 0.5f))
        assertContentEquals(longArrayOf(0, 5, 4, 3, 6, 2, 7), networkIds.single())
        assertContentEquals(SoundShape.alignment(IntArray(7) { 2 }), alignments.single())
        assertEquals(1200 + 12000, wave.size)
        assertTrue(wave.take(1200).any { it != 0f })
        assertTrue(wave.drop(1200).all { it == 0f })
    }

    @Test
    fun theRawTextIsRewrittenBeforeEverything() {
        val seen = mutableListOf<String>()
        val pieces = sentences { seen += it; "во\u0300да" }.pieces(" 2 ч.л. ")
        assertEquals(listOf(" 2 ч.л. "), seen)
        assertEquals(listOf(SpeechPiece("во\u0300да", 0.65f)), pieces)
    }

    @Test
    fun aNumberWithoutANameIsReadDigitByDigit() {
        val text = sentences().pieces("Баркод 3800123456789.").single().text.filterNot { it == '\u0300' }
        assertEquals("Баркод три осем нула, нула едно две, три четири пет, шест седем осем, девет.", text)
    }

    @Test
    fun noNumberIsTooLargeToBeRead() {
        for (number in listOf(
            "1000000000000", "1 000 000 000 000", "1\u00A0000\u00A0000\u00A0000\u00A0000", "1 000 000 000 0000",
            "1234 567 890 123 456", "12345678901234567890123", "3800123456789,5", "0,3800123456789", "№3800123456789г",
            "3800123456789 г", "3800123456789-3800123456790", "3800123456789%", "3800123456789 лв.",
            "1.000.000.000.000", "-3800123456789", "+3800123456789", "3800123456789:15", "15:3800123456789",
            "ISBN9789540000000", "№ 3800123456789", "3800123456789-ти", "01.02.3800123456789", "3800123456789/3800123456789",
            "3800123456789 x 3800123456789 см",
        )) {
            for (text in listOf(number, "Код $number.", "от $number до $number кг", "($number)")) {
                assertTrue(sentences().pieces(text).isNotEmpty(), text)
            }
        }
    }

    @Test
    fun numbersWithANameKeepIt() {
        val text = sentences().pieces("999 999 999 999").single().text.filterNot { it == '\u0300' }
        assertTrue(text.startsWith("деветстотин") || text.startsWith("девет стотин"), text)
    }
}
