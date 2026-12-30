package io.github.dizag.trackpad.speech

import android.content.res.AssetManager
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
import io.github.dizag.trackpad.core.dictation.SAMPLE_RATE

/** A model from the assets, run by sherpa-onnx. Creating it loads the model. */
class SherpaEngine(assets: AssetManager, private val model: SpeechModel) : SpeechEngine {
    private val recognizer = OfflineRecognizer(
        assets,
        OfflineRecognizerConfig(
            modelConfig = OfflineModelConfig(
                transducer = OfflineTransducerModelConfig(
                    encoder = "${model.folder}/encoder.int8.onnx",
                    decoder = "${model.folder}/decoder.int8.onnx",
                    joiner = "${model.folder}/joiner.int8.onnx",
                ),
                tokens = "${model.folder}/tokens.txt",
                modelType = model.type,
                numThreads = 2,
            ),
            decodingMethod = model.decoding,
        ),
    )

    override fun transcribe(samples: FloatArray): String {
        val stream = recognizer.createStream()
        try {
            stream.acceptWaveform(model.silence.addTo(samples), SAMPLE_RATE)
            recognizer.decode(stream)
            return recognizer.getResult(stream).text.trim()
        } finally {
            stream.release()
        }
    }
}
