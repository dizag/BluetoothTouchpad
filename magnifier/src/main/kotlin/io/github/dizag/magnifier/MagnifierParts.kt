package io.github.dizag.magnifier

import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.util.Log
import io.github.dizag.magnifier.camera.CameraEvents
import io.github.dizag.magnifier.camera.CameraView
import io.github.dizag.magnifier.camera.MagnifierCamera
import io.github.dizag.magnifier.core.reading.Speaker
import io.github.dizag.magnifier.core.text.PageCleaner
import io.github.dizag.magnifier.core.text.WordFixer
import io.github.dizag.magnifier.core.text.WordList
import io.github.dizag.magnifier.core.voice.BreaksBetweenAmounts
import io.github.dizag.magnifier.core.voice.KitchenAmounts
import io.github.dizag.magnifier.core.voice.SentenceVoice
import io.github.dizag.magnifier.ocr.CameraPageReader
import io.github.dizag.magnifier.ocr.PaddleModels
import io.github.dizag.magnifier.ocr.WorkerPool
import io.github.dizag.magnifier.ocr.toPicture
import io.github.dizag.magnifier.voice.AndroidTtsEngine
import io.github.dizag.magnifier.voice.BulgarianVoice
import io.github.dizag.magnifier.voice.FocusedPlayer
import io.github.dizag.magnifier.voice.PhoneAudioFocus
import io.github.dizag.magnifier.voice.PhoneVoice
import io.github.dizag.magnifier.voice.TrackSink
import io.github.dizag.magnifier.voice.VoiceByLanguage
import io.github.dizag.magnifier.voice.VoiceFiles
import io.github.dizag.shared.LoadedOnce
import io.github.dizag.shared.ThreadQueue

/** Puts the magnifier together. It lives as long as the process, and so do the threads and the models. */
class MagnifierParts(private val context: Context) {
    private val main = MainThread()

    /** Apart from the recognition, which can take seconds while the camera has frames to measure. */
    private val photos = ThreadQueue("photos")
    private val models = LoadedOnce(
        load = { PaddleModels(context.assets, WorkerPool()).open() },
        worker = ThreadQueue("recognition"),
        main = main,
        name = "Recognition",
        report = ::report,
    )
    private val sentences = LoadedOnce<SentenceVoice>(
        load = { VoiceFiles(context.assets, KitchenAmounts::inWords).open() },
        worker = ThreadQueue("voice"),
        main = main,
        name = "Voice",
        report = ::report,
    )

    /** Its thread is busy for as long as something is heard, while the next sentence is made on the other. */
    private val player = FocusedPlayer(
        focus = PhoneAudioFocus(context.getSystemService(AudioManager::class.java)),
        sink = TrackSink(),
        worker = ThreadQueue("player"),
        main = main,
        report = ::report,
    )
    private val bulgarian = BulgarianVoice(sentences, player, main)

    /** Loads what takes long, once, while the person aims. It may be called each time the camera opens. */
    fun prepare() {
        models.prepare()
        sentences.prepare()
    }

    fun magnifier(): Magnifier<Bitmap> {
        val phone = PhoneVoice({ onReady, onDone -> AndroidTtsEngine.open(context, onReady, onDone) }, main)
        return Magnifier(
            reader = { camera, onPhoto -> CameraPageReader(camera, models, main, { it.toPicture() }, onPhoto) },
            cleaner = PageCleaner(WordFixer(NO_WORDS), BreaksBetweenAmounts),
            speaker = voices(phone),
            main = main,
            release = phone::close,
        )
    }

    fun camera(context: Context, view: CameraView, events: CameraEvents) =
        MagnifierCamera(context, view, events, photos, main)

    private fun voices(phone: Speaker): Speaker = VoiceByLanguage(bulgarian = bulgarian, others = phone)

    private fun report(failure: String) {
        Log.w("Magnifier", failure)
    }

    private companion object {
        /** Without a list only those letters are put right that no word can have. */
        val NO_WORDS = WordList { false }
    }
}
