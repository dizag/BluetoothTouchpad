package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.core.reading.PageReader
import io.github.dizag.magnifier.core.reading.PageResult
import io.github.dizag.magnifier.core.reading.ReadingFlow
import io.github.dizag.magnifier.core.reading.ReadingState
import io.github.dizag.magnifier.core.reading.Stage
import io.github.dizag.magnifier.core.reading.VoiceNote
import io.github.dizag.magnifier.core.text.PageCleaner
import io.github.dizag.magnifier.core.text.PageLine
import io.github.dizag.magnifier.core.text.ReadingLanguage
import io.github.dizag.magnifier.core.text.WordFixer
import io.github.dizag.magnifier.core.text.WordList
import io.github.dizag.magnifier.core.voice.BreaksBetweenAmounts
import io.github.dizag.magnifier.core.voice.BulgarianSentences
import io.github.dizag.magnifier.core.voice.KitchenAmounts
import io.github.dizag.magnifier.core.voice.SoundNetwork
import io.github.dizag.magnifier.core.voice.StressNetwork
import io.github.dizag.magnifier.core.voice.VoiceData
import io.github.dizag.shared.LoadedOnce
import io.github.dizag.shared.ManualQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The voices put together as in the app, on a phone that has no voice; only the networks and the player are fakes. */
class BulgarianRecipeTest {
    private val worker = ManualQueue()
    private val main = ManualQueue()
    private val player = FakePlayer()
    private val start = FakeStart()

    /** What the network of the sounds is asked to say, piece by piece. */
    private val sounds = mutableListOf<List<Long>>()

    private val sentences = BulgarianSentences(
        StressNetwork { FloatArray(it.wordCount * it.vowelCount) },
        SoundNetwork { ids, _ ->
            sounds += ids.toList()
            FloatArray(1250) { 0.5f }
        },
        VoiceData(emptyMap(), emptyMap(), emptyMap(), listOf("[UNK]", "[CLS]", "[SEP]"), SYMBOLS),
        KitchenAmounts::inWords,
    )
    private val voices = VoiceByLanguage(
        bulgarian = BulgarianVoice(LoadedOnce({ sentences }, worker, main, "Voice") {}, player, main),
        others = PhoneVoice(start::open, main),
    )

    /** The state of the page once all that can be said was said. */
    private fun stateAfter(text: String): ReadingState {
        val states = mutableListOf<ReadingState>()
        val page = object : PageReader {
            override fun read(onResult: (PageResult) -> Unit) = onResult(PageResult.Part(listOf(lineOf(text)), last = true))
            override fun cancel() = Unit
        }
        val cleaner = PageCleaner(WordFixer(WordList { false }), BreaksBetweenAmounts)
        ReadingFlow(page, cleaner, voices) { states += it }.capture()
        if (start.count > 0) start.answer(FakeEngine().apply { offers = emptyList() })
        repeat(20) {
            worker.runAll()
            main.runAll()
            player.answer(PlayEnd.PLAYED)
        }
        return states.last()
    }

    private fun lineOf(text: String) =
        PageLine(text, confidence = 0.95f, left = 0f, top = 0f, right = 400f, bottom = 20f)

    private fun soundsOf(text: String): List<List<Long>> {
        sounds.clear()
        stateAfter(text)
        return sounds.toList()
    }

    @Test
    fun theAmountsOfARecipeReachTheNetworkInWords() {
        val written = soundsOf("Добавете 1/2 ч.л. сол и разбъркайте.")
        assertTrue(written.single().size > 30)
        assertEquals(soundsOf("Добавете половин чаена лъжица сол и разбъркайте."), written)
    }

    @Test
    fun bulgarianIsReadWithNoVoiceOnThePhoneAndGivesNoHint() {
        val state = stateAfter("Разбийте яйцата със захарта.")
        assertEquals(ReadingLanguage.BULGARIAN, state.language)
        assertEquals(Stage.READY, state.stage)
        assertNull(state.voice)
        assertEquals(1, player.played.size)
        assertEquals(0, start.count)
    }

    @Test
    fun aMissingEnglishOrFrenchVoiceIsStillTold() {
        val pages = mapOf(
            ReadingLanguage.ENGLISH to "Beat the eggs with the sugar and add the flour.",
            ReadingLanguage.FRENCH to "Battez les œufs avec le sucre et ajoutez la farine.",
        )
        for ((language, text) in pages) {
            val state = stateAfter(text)
            assertEquals(language, state.language)
            assertEquals(VoiceNote.MISSING, state.voice)
        }
    }

    private companion object {
        /** Enough to tell the words apart. The first is the silence at the start. */
        val SYMBOLS = listOf("$") + " .,abdefijklmnoprstuvxzɔɛɤɐʃʒɡɫʲˈ".map { "$it" }
    }
}
