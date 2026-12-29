package io.github.dizag.trackpad

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.dizag.trackpad.speech.SherpaEngine
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Test
import org.junit.runner.RunWith

/** The model loads and runs. Silence never reaches it, so this needs sound. */
@RunWith(AndroidJUnit4::class)
class SherpaEngineTest {
    private val app = ApplicationProvider.getApplicationContext<App>()

    @Test
    fun transcribesSoundAndAVeryShortPiece() {
        val engine = SherpaEngine(app.assets)

        engine.transcribe(tone(16_000))
        engine.transcribe(tone(100))
    }

    /** 440 Hz at half of full scale. */
    private fun tone(samples: Int) =
        FloatArray(samples) { (0.5 * sin(2 * PI * 440 * it / 16_000)).toFloat() }
}
