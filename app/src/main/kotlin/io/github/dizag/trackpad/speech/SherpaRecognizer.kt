package io.github.dizag.trackpad.speech

import android.content.res.AssetManager
import android.util.Log
import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.core.dictation.SpeechRecognizer

/** The recogniser of the app: sherpa-onnx on a thread of its own, loading from the start. */
class SherpaRecognizer(assets: AssetManager, core: TaskQueue) : SpeechRecognizer by QueuedRecognizer(
    load = { SherpaEngine(assets) },
    worker = ThreadQueue("speech"),
    core = core,
    report = { Log.w("Speech", it) },
)
