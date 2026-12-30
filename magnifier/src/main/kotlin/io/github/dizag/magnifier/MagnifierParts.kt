package io.github.dizag.magnifier

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import io.github.dizag.magnifier.camera.CameraEvents
import io.github.dizag.magnifier.camera.CameraView
import io.github.dizag.magnifier.camera.MagnifierCamera
import io.github.dizag.magnifier.core.reading.Speaker
import io.github.dizag.magnifier.core.text.PageCleaner
import io.github.dizag.magnifier.core.text.WordFixer
import io.github.dizag.magnifier.core.text.WordList
import io.github.dizag.magnifier.ocr.CameraPageReader
import io.github.dizag.magnifier.ocr.PaddleModels
import io.github.dizag.magnifier.ocr.WorkerPool
import io.github.dizag.magnifier.ocr.toPicture
import io.github.dizag.magnifier.voice.AndroidTtsEngine
import io.github.dizag.magnifier.voice.PhoneVoice
import io.github.dizag.magnifier.voice.VoiceByLanguage

/** Puts the magnifier together. It lives as long as the process, and so do the threads and the models. */
class MagnifierParts(private val context: Context) {
    private val main = MainThread()

    /** Apart from the recognition, which can take seconds while the camera has frames to measure. */
    private val photos = WorkerThread("photos")
    private val models = LoadedOnce(
        load = { PaddleModels(context.assets, WorkerPool()).open() },
        worker = WorkerThread("recognition"),
        main = main,
        name = "Recognition",
        report = { Log.w("Magnifier", it) },
    )

    /** Loads what takes long, once, while the person aims. It may be called each time the camera opens. */
    fun prepare() {
        models.prepare()
    }

    fun magnifier(): Magnifier<Bitmap> {
        val phone = PhoneVoice({ onReady, onDone -> AndroidTtsEngine.open(context, onReady, onDone) }, main)
        return Magnifier(
            reader = { camera, onPhoto -> CameraPageReader(camera, models, main, { it.toPicture() }, onPhoto) },
            cleaner = PageCleaner(WordFixer(NO_WORDS)),
            speaker = voices(phone),
            main = main,
            release = phone::close,
        )
    }

    fun camera(context: Context, view: CameraView, events: CameraEvents) =
        MagnifierCamera(context, view, events, photos, main)

    private fun voices(phone: Speaker): Speaker = VoiceByLanguage(bulgarian = phone, others = phone)

    private companion object {
        /** Without a list only those letters are put right that no word can have. */
        val NO_WORDS = WordList { false }
    }
}
