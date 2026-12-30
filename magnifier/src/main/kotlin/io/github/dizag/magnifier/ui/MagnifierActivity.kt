package io.github.dizag.magnifier.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.View
import io.github.dizag.magnifier.Magnifier
import io.github.dizag.magnifier.MagnifierHost
import io.github.dizag.magnifier.MagnifierScreen
import io.github.dizag.magnifier.Moment
import io.github.dizag.magnifier.R
import io.github.dizag.magnifier.camera.CameraView
import io.github.dizag.magnifier.camera.MagnifierCamera
import io.github.dizag.magnifier.camera.PlaceWatch
import io.github.dizag.magnifier.core.text.ReadingLanguage
import io.github.dizag.magnifier.voice.VoiceDownload

/** The one screen of the magnifier. It only connects the parts to the phone. */
class MagnifierActivity : Activity(), MagnifierScreen<Bitmap> {
    private val parts by lazy { hostOf(this).magnifierParts }
    private lateinit var magnifier: Magnifier<Bitmap>
    private lateinit var view: MagnifierView
    private lateinit var camera: MagnifierCamera
    private lateinit var place: PlaceWatch
    private val voices = VoiceDownload(this)

    /** What a turned phone hands to its new screen. It stays in memory. */
    private class Kept(val magnifier: Magnifier<Bitmap>, val place: Int)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(hostOf(newBase).inChosenLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The phone took the name of the screen in its own language.
        setTitle(R.string.magnifier_app_name)
        // The phone would keep a picture of the page in a file.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setRecentsScreenshotEnabled(false)
        val kept = lastNonConfigurationInstance as Kept?
        magnifier = kept?.magnifier ?: parts.magnifier()

        setContentView(R.layout.activity_magnifier)
        val root = findViewById<View>(R.id.magnifier)
        root.keepInSafeArea()
        view = MagnifierView(root, Wishes())
        val picture = findViewById<CameraView>(R.id.camera)
        camera = parts.camera(this, picture, magnifier)
        AimingTouch(this, camera).listenOn(picture)
        place = PlaceWatch(picture, ::reopenCamera)
        view.reading.returnTo(kept?.place ?: 0)
    }

    override fun onStart() {
        super.onStart()
        magnifier.seenOn(this)
        magnifier.come()
        parts.prepare()
        openCamera()
        place.start()
    }

    /** The person may have got a voice meanwhile. */
    override fun onResume() {
        super.onResume()
        magnifier.reading.voicesChanged()
    }

    override fun onStop() {
        place.stop()
        closeCamera()
        if (!isChangingConfigurations) magnifier.leave()
        magnifier.unseen()
        super.onStop()
    }

    override fun onDestroy() {
        if (!isChangingConfigurations) magnifier.close()
        super.onDestroy()
    }

    override fun onRetainNonConfigurationInstance(): Any = Kept(magnifier, view.reading.place)

    override fun show(moment: Moment<Bitmap>) =
        view.show(contentOf(moment, canGetVoice = { voices.intent() != null }), moment.photo)

    override fun askForCamera() = requestPermissions(arrayOf(Manifest.permission.CAMERA), CAMERA_QUESTION)

    /** An interrupted question comes back without an answer. */
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        if (requestCode != CAMERA_QUESTION) return
        val isAllowed = grantResults.firstOrNull()?.let { it == PackageManager.PERMISSION_GRANTED }
        magnifier.cameraAnswered(isAllowed)
        if (isAllowed == true) camera.open()
    }

    private fun openCamera() {
        magnifier.connect(camera, camera::torch)
        camera.open()
    }

    /** The camera first: a photo being taken still reaches the page. */
    private fun closeCamera() {
        camera.close()
        magnifier.disconnect()
    }

    private fun reopenCamera() {
        closeCamera()
        openCamera()
    }

    private fun open(screen: Intent?) {
        try {
            screen?.let(::startActivity)
        } catch (failure: ActivityNotFoundException) {
            notOpened(failure)
        } catch (failure: SecurityException) {
            notOpened(failure)
        }
    }

    private fun notOpened(failure: Exception) {
        Log.w("Magnifier", "The screen was not opened: ${failure.javaClass.simpleName}")
    }

    // The application is not attached to the screen from the beginning, so it is reached through the context.
    private fun hostOf(context: Context) = context.applicationContext as MagnifierHost

    private fun appSettings() =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))

    private inner class Wishes : ScreenWishes {
        override fun torch(on: Boolean) = magnifier.torchByHand(on)
        override fun capture() = magnifier.reading.capture()
        override fun readAgain() = magnifier.reading.readAgain()
        override fun stop() = magnifier.reading.stop()
        override fun newPhoto() = magnifier.reading.newPhoto()
        override fun choose(language: ReadingLanguage?) = magnifier.reading.choose(language)

        override fun accept(offer: Offer) = when (offer) {
            Offer.GET_VOICE -> open(voices.intent())
            Offer.ALLOW_CAMERA -> magnifier.askForCamera()
            Offer.OPEN_SETTINGS -> open(appSettings())
            Offer.TRY_AGAIN -> reopenCamera()
        }
    }

    private companion object {
        const val CAMERA_QUESTION = 1
    }
}
