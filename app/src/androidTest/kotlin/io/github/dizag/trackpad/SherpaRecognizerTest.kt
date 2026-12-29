package io.github.dizag.trackpad

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.dizag.trackpad.audio.SampleBuffer
import io.github.dizag.trackpad.core.dictation.Recognition
import io.github.dizag.trackpad.core.typing.SpokenLanguage
import io.github.dizag.trackpad.speech.sherpaRecognizer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SherpaRecognizerTest {
    private val app = ApplicationProvider.getApplicationContext<App>()
    private val recognizer = sherpaRecognizer(app.assets, CoreThread())

    @Test
    fun recognisesKnownPhrase() {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        assumeTrue("$PHRASE_FILE is not recorded yet", PHRASE_FILE in assets.list("").orEmpty())
        val wav = assets.open(PHRASE_FILE).use { it.readBytes() }

        assertEquals("добър ден", recognise(samplesOf(wav)))
    }

    @Test
    fun silenceGivesEmpty() {
        assertEquals("", recognise(FloatArray(2 * 16_000)))
    }

    private fun recognise(samples: FloatArray): String {
        val done = CountDownLatch(1)
        var result: Recognition? = null
        recognizer.recognize(samples, SpokenLanguage.BULGARIAN) {
            result = it
            done.countDown()
        }
        assertTrue("no answer", done.await(60, TimeUnit.SECONDS))
        return (result as Recognition.Text).text
    }

    /** The samples of a 16 kHz, mono, 16-bit PCM WAV file. */
    private fun samplesOf(wav: ByteArray): FloatArray {
        val bytes = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
        // Chunks follow the 12-byte RIFF header: a four-letter name, a length and the content.
        var at = 12
        var format: List<Int>? = null
        while (at + 8 <= wav.size) {
            val name = String(wav, at, 4, Charsets.US_ASCII)
            val length = bytes.getInt(at + 4)
            val content = at + 8
            if (name == "fmt ") {
                format = listOf(
                    bytes.getShort(content).toInt(),
                    bytes.getShort(content + 2).toInt(),
                    bytes.getInt(content + 4),
                    bytes.getShort(content + 14).toInt(),
                )
            }
            if (name == "data") {
                assertEquals("PCM, mono, 16 kHz, 16 bits", listOf(1, 1, 16_000, 16), format)
                val pcm = ShortArray(length / 2) { bytes.getShort(content + 2 * it) }
                return SampleBuffer().apply { append(pcm, pcm.size) }.toFloatArray()
            }
            at = content + length + length % 2
        }
        error("no sound in $PHRASE_FILE")
    }

    private companion object {
        const val PHRASE_FILE = "dobar_den_16k.wav"
    }
}
