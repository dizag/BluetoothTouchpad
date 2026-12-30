package io.github.dizag.trackpad.speech

import android.content.res.AssetManager
import android.util.Log
import io.github.dizag.shared.TaskQueue
import io.github.dizag.shared.ThreadQueue
import io.github.dizag.trackpad.core.dictation.SpeechRecognizer
import io.github.dizag.trackpad.core.typing.SpokenLanguage

/**
 * The recogniser of the app: sherpa-onnx on a thread of its own. The Bulgarian model loads from the
 * start; the larger one of the other languages takes memory only once one of them is spoken.
 */
fun sherpaRecognizer(assets: AssetManager, core: TaskQueue): SpeechRecognizer {
    val worker = ThreadQueue("speech")
    fun recognizer(model: SpeechModel) =
        QueuedRecognizer({ SherpaEngine(assets, model) }, worker, core, { Log.w("Speech", it) })

    val bulgarian = recognizer(SpeechModel.BULGARIAN).apply { prepare() }
    val latin = recognizer(SpeechModel.LATIN)
    return LanguageRecognizer {
        when (it) {
            SpokenLanguage.BULGARIAN -> bulgarian
            SpokenLanguage.ENGLISH, SpokenLanguage.FRENCH -> latin
        }
    }
}
