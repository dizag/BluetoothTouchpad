package io.github.dizag.magnifier.core.voice

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** What may differ between the platforms: the regular expressions with Cyrillic, spaces, large and small letters. */
class BulgarianVoiceTest {
    private val data = VoiceData(
        acronyms = mapOf("БДЖ" to "бедеже"),
        numberStress = mapOf("единайсет" to 2),
        latinWords = mapOf("hello" to "хелоу"),
        stressPieces = listOf("[UNK]", "[CLS]", "[SEP]", "вода", "##та", "."),
        symbols = listOf("", " ", "a", "d", "ɔ", "v", "ˈ", "t", ".", "s", "z", "ɡ", "r"),
    )
    private val normalizer = BulgarianNormalizer(data)
    private val stress = StressInput(data)

    @Test
    fun wordBoundariesKnowCyrillic() {
        assertEquals("град Перник, д-ра", normalizer.normalize("гр. Перник, д-ра"))
        assertEquals("доктор", normalizer.normalize("д-р"))
        assertEquals("агр. и", normalizer.normalize("агр. и"))
    }

    @Test
    fun noBreakSpaceIsSpace() = assertEquals("пет милиграма", normalizer.normalize("5\u00A0мг"))

    @Test
    fun capitalsAreFoundWhereTheCaseDoesNotMatter() =
        assertEquals("Към две хиляди двайсет и шеста", normalizer.normalize("Към 2026"))

    @Test
    fun endOfTextEndsUnit() = assertEquals("два лева и пет стотинки", normalizer.normalize("2,05 лв."))

    @Test
    fun letterWithSeparateMarkIsOneLetter() = assertEquals("мой", normalizer.normalize("мои\u0306"))

    @Test
    fun onlyUnknownWordsAreAsked() {
        assertEquals(listOf(null), stress.prepare("единайсет").batches)
        val batch = assertNotNull(stress.prepare("Водата.").batches.single())
        assertContentEquals(longArrayOf(1, 3, 4, 5, 2), batch.ids)
        assertContentEquals(longArrayOf(-1, 0, 0, -1, -1), batch.tokWord)
        assertContentEquals(floatArrayOf(1f), batch.cap)
    }

    @Test
    fun choiceIsMarkedInItsSentence() {
        val text = stress.prepare("Водата. Единайсет.")
        assertNull(text.batches.last())
        assertEquals("Вода\u0300та. Едина\u0300йсет.", text.apply(listOf(intArrayOf(1), null)))
    }

    @Test
    fun soundsFollowStart() =
        assertContentEquals(longArrayOf(0, 5, 4, 3, 6, 2, 8), BulgarianPhonemes(data).ids("вода\u0300."))

    @Test
    fun wordsWithMoreSpacesBetweenThemAreSaidTogether() {
        val together = BulgarianPhonemes(data).ids("с гора")
        assertEquals("z", data.symbols[together[1].toInt()])
        assertContentEquals(together, BulgarianPhonemes(data).ids("с  гора").copyOf(together.size))
    }

    @Test
    fun shortSentenceJoinsTheNext() = assertEquals(
        listOf(SpeechPiece("Да. Това е по-дълго изречение?", 0.8f), SpeechPiece("Край…", 1.05f)),
        SpeechPieces.of("Да. Това е по-дълго изречение? Край…"),
    )
}
