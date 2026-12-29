package io.github.dizag.trackpad.speech

import android.content.res.AssetManager
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig

/** The Bulgarian model from the assets, run by sherpa-onnx. Creating it loads the model. */
class SherpaEngine(assets: AssetManager) : SpeechEngine {
    private val recognizer = OfflineRecognizer(
        assets,
        OfflineRecognizerConfig(
            modelConfig = OfflineModelConfig(
                transducer = OfflineTransducerModelConfig(
                    encoder = "speech/encoder.int8.onnx",
                    decoder = "speech/decoder.int8.onnx",
                    joiner = "speech/joiner.int8.onnx",
                ),
                tokens = "speech/tokens.txt",
                modelType = "transducer",
                numThreads = 2,
            ),
            decodingMethod = "modified_beam_search",
        ),
    )

    override fun transcribe(samples: FloatArray): String {
        val stream = recognizer.createStream()
        try {
            // A very short piece can be too little for the model; silence at the end makes it enough.
            val enough = if (samples.size < SHORTEST) samples.copyOf(SHORTEST) else samples
            stream.acceptWaveform(enough, SAMPLE_RATE)
            recognizer.decode(stream)
            return recognizer.getResult(stream).text.trim()
        } finally {
            stream.release()
        }
    }

    private companion object {
        const val SAMPLE_RATE = 16_000
        const val SHORTEST = SAMPLE_RATE / 2
    }
}
