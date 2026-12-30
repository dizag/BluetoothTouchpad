package io.github.dizag.magnifier.core.voice

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Each stage makes of every text what the original code makes of it. */
class GoldenSentencesTest {
    private val sentences = GoldenVoice.sentences.filterNot { it.fails }
    private val normalizer = BulgarianNormalizer(GoldenVoice.data)
    private val stress = StressInput(GoldenVoice.data)
    private val phonemes = BulgarianPhonemes(GoldenVoice.data)

    @Test
    fun thereAreEnoughSentences() = assertTrue(sentences.size >= 200)

    @Test
    fun loneSignsAndLettersAreNamed() = sentences.forEach { assertEquals(it.alone, LoneText.read(it.text), it.text) }

    @Test
    fun textIsNormalised() = sentences.forEach { assertEquals(it.normal, normalizer.normalize(it.text)) }

    @Test
    fun stressModelIsAskedTheSame() = sentences.forEach { sentence ->
        val asked = stress.prepare(sentence.text).batches
        assertEquals(sentence.batches.map { it?.dropLast(1) }, asked.map { it?.numbers() }, sentence.text)
    }

    @Test
    fun chosenVowelsAreMarked() = sentences.forEach { sentence ->
        val choices = sentence.batches.map { it?.last()?.toIntArray() }
        assertEquals(sentence.stressed, stress.prepare(sentence.text).apply(choices))
    }

    @Test
    fun textIsCutIntoPiecesWithPauses() = sentences.forEach { sentence ->
        assertEquals(sentence.pieces.map { it.piece }, SpeechPieces.of(sentence.stressed.orEmpty()), sentence.text)
    }

    @Test
    fun piecesBecomeSounds() = sentences.flatMap { it.pieces }.forEach {
        assertContentEquals(it.ids.toLongArray(), phonemes.ids(it.piece.text), it.piece.text)
    }

    @Test
    fun numberThatTheOriginalCannotReadIsRefused() = GoldenVoice.sentences.filter { it.fails }.forEach {
        assertFailsWith<IllegalArgumentException>(it.text) { stress.prepare(it.text) }
    }
}

private fun StressBatch.numbers(): List<List<Int>> = listOf(
    listOf(wordCount, letterCount, vowelCount),
    ids.map(Long::toInt),
    tokWord.map(Long::toInt),
    chars.map(Long::toInt),
    vpos.map(Long::toInt),
    vmask.map { if (it) 1 else 0 },
    cap.map(Float::toInt),
)
