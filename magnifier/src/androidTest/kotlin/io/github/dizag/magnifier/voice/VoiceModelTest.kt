package io.github.dizag.magnifier.voice

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.dizag.magnifier.core.voice.KitchenAmounts
import io.github.dizag.magnifier.core.voice.SentenceVoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.sqrt

/** The real networks say recipes. The lengths, in samples, are of the original on a computer. */
@RunWith(AndroidJUnit4::class)
class VoiceModelTest {
    @Test
    fun saysWhatToCut() = assertIsSaid("Нарежете лука на ситно и го запържете в две лъжици олио.", 96_960)

    @Test
    fun saysWhatToMix() = assertIsSaid("Пресейте брашното, добавете щипка сол и разбъркайте с топлата вода.", 122_880)

    @Test
    fun saysNumbers() =
        assertIsSaid("Печете на 180 градуса около 45 минути, докато коричката стане златиста.", 163_440)

    /** The original does not know the amounts of recipes, so here there is no length of it to compare with. */
    @Test
    fun saysAmountsAsIfTheyWereWrittenInWords() {
        val written = voice.pieces("Смесете 1 1/2 ч.ч. брашно, 2 с.л. олио и 1.250 кг месо за 4 човека.")
        val inWords = voice.pieces(
            "Смесете една и половина чаени чаши брашно, две супени лъжици олио и едно цяло и двеста и педесет " +
                "килограма месо за четирима човека.",
        )
        assertEquals(inWords, written)
        assertIsHeard(voice.sound(written.single()))
    }

    private fun assertIsSaid(text: String, length: Int) {
        val sound = voice.sound(voice.pieces(text).single())
        assertEquals(length.toDouble(), sound.size.toDouble(), length * TOLERANCE)
        assertIsHeard(sound)
    }

    private fun assertIsHeard(sound: FloatArray) {
        val loudness = sqrt(sound.sumOf { it.toDouble() * it } / sound.size)
        assertTrue("Loudness $loudness", loudness > SILENCE)
    }

    private companion object {
        const val TOLERANCE = 0.01
        const val SILENCE = 0.01

        /** Opened once for all the tests, for the networks stay open. */
        val voice: SentenceVoice by lazy {
            VoiceFiles(ApplicationProvider.getApplicationContext<Context>().assets, KitchenAmounts::inWords).open()
        }
    }
}
