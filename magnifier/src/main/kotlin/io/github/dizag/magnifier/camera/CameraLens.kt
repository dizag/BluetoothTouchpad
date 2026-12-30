package io.github.dizag.magnifier.camera

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import io.github.dizag.magnifier.TaskQueue
import io.github.dizag.magnifier.asExecutor
import java.util.concurrent.ExecutionException

/** Photos and light of one open camera. The photos are unpacked on [worker]. */
class CameraLens(
    private val camera: Camera,
    private val capture: ImageCapture,
    private val worker: TaskQueue,
    private val main: TaskQueue,
) : Lens<Bitmap> {
    private val later = Handler(Looper.getMainLooper())

    override fun shoot(onPhoto: (Bitmap?) -> Unit) {
        capture.takePicture(worker.asExecutor(), object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val photo = image.use(::unpacked)
                main.post { onPhoto(photo) }
            }

            override fun onError(exception: ImageCaptureException) {
                Log.w(TAG, "No photo: ${exception.imageCaptureError}")
                main.post { onPhoto(null) }
            }
        })
    }

    override fun light(on: Boolean, onDone: (Boolean) -> Unit) {
        val change = camera.cameraControl.enableTorch(on)
        change.addListener({
            val worked = try {
                change.get()
                true
            } catch (_: ExecutionException) {
                false
            }
            later.postDelayed({ onDone(worked) }, if (worked) SETTLING_MS else 0)
        }, main.asExecutor())
    }

    private fun unpacked(image: ImageProxy): Bitmap? = try {
        image.uprightPhoto()
    } catch (failure: RuntimeException) {
        Log.w(TAG, "The photo was not unpacked: ${failure.javaClass.simpleName}")
        null
    }

    private companion object {
        const val TAG = "CameraLens"

        /** The camera needs some frames to expose anew after the light has changed. */
        const val SETTLING_MS = 600L
    }
}
