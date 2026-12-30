package io.github.dizag.magnifier.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import androidx.camera.core.CameraInfoUnavailableException
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import io.github.dizag.magnifier.TaskQueue
import io.github.dizag.magnifier.asExecutor
import java.util.concurrent.ExecutionException

/**
 * The camera at the back of the phone, shown in [view]. It can be opened again after closing, and each time begins at
 * the usual zoom with the torch off. When there is no picture [events] say why, and nothing is thrown. The permission is
 * asked for by the screen. [worker] measures the frames and unpacks the photos; everything else is on [main].
 */
class MagnifierCamera(
    private val context: Context,
    private val view: CameraView,
    private val events: CameraEvents,
    private val worker: TaskQueue,
    private val main: TaskQueue,
) : CameraControl {
    /** The latest wish to have the camera open; null when it is to be closed. */
    private var wish: Any? = null
    private var camera: OpenCamera? = null

    /** Nothing happens if it is open. After a trouble it is tried again. */
    fun open() {
        if (camera?.isBroken == true) close()
        if (wish != null) return
        val mine = Any()
        wish = mine
        when {
            !isAllowed() -> main.post { giveUp(mine, CameraTrouble.NO_PERMISSION) }
            !hasAny() -> main.post { giveUp(mine, CameraTrouble.NO_CAMERA) }
            else -> load(mine)
        }
    }

    override fun close() {
        wish = null
        camera?.close()
        camera = null
    }

    override fun take(onPhotos: (List<Bitmap>) -> Unit) =
        camera?.take(onPhotos) ?: main.post { onPhotos(emptyList()) }

    override fun zoomBy(factor: Float) {
        camera?.zoomBy(factor)
    }

    override fun focusAt(x: Float, y: Float) {
        camera?.focusAt(x, y)
    }

    override fun torch(on: Boolean) {
        camera?.torch(on)
    }

    private fun isAllowed() =
        context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    private fun hasAny() = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    private fun load(mine: Any) {
        val loading = ProcessCameraProvider.getInstance(context)
        loading.addListener({
            try {
                val provider = loading.get()
                view.whenLaidOut { if (wish === mine) bind(provider, mine) }
            } catch (failure: ExecutionException) {
                failed(mine, failure)
            }
        }, main.asExecutor())
    }

    private fun bind(provider: ProcessCameraProvider, mine: Any) {
        try {
            if (!provider.hasCamera(BACK)) return giveUp(mine, CameraTrouble.NO_CAMERA)
            val opened = OpenCamera(provider, BACK, view, events, worker, main)
            camera = opened
            opened.start()
        } catch (failure: CameraInfoUnavailableException) {
            failed(mine, failure)
        } catch (failure: IllegalArgumentException) {
            failed(mine, failure)
        } catch (failure: IllegalStateException) {
            failed(mine, failure)
        }
    }

    private fun failed(mine: Any, failure: Exception) {
        Log.w(TAG, "The camera was not opened: ${failure.javaClass.simpleName}")
        giveUp(mine, CameraTrouble.FAILED)
    }

    /** The camera may be opened again, for example after the permission was given. */
    private fun giveUp(mine: Any, trouble: CameraTrouble) {
        if (wish !== mine) return
        wish = null
        events.onTrouble(trouble)
    }

    private companion object {
        const val TAG = "MagnifierCamera"
        val BACK: CameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
    }
}
