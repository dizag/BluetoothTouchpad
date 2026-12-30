package io.github.dizag.magnifier.camera

import android.graphics.Bitmap
import androidx.camera.camera2.interop.applyCamera2InteropAsync
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.DisplayOrientedMeteringPointFactory
import androidx.camera.core.FocusMeteringAction
import androidx.camera.lifecycle.ProcessCameraProvider
import io.github.dizag.magnifier.TaskQueue
import io.github.dizag.magnifier.asExecutor

/**
 * The camera from one opening to its closing, on the main thread. It throws [IllegalArgumentException] or
 * [IllegalStateException] when this [lens] cannot be opened. The [view] is laid out already.
 */
class OpenCamera(
    provider: ProcessCameraProvider,
    lens: CameraSelector,
    private val view: CameraView,
    private val events: CameraEvents,
    private val worker: TaskQueue,
    private val main: TaskQueue,
) : CameraControl {
    private val life = CameraLife()
    private val exposure = ExposureWatch()
    private val streams = CameraStreams(view.display.rotation)
    private val camera: Camera

    /** Only while there is a picture. A camera that was taken away and came back begins anew, with the torch off. */
    private var series: PhotoSeries<Bitmap>? = null
    private var zoom: Zoom? = null

    /** It will not come back by itself. */
    var isBroken = false
        private set

    init {
        streams.preview.setSurfaceProvider(main.asExecutor(), view)
        streams.analysis.setAnalyzer(
            worker.asExecutor(),
            FrameWatch({ exposure.latest }) { look -> main.post { if (series != null) events.onLook(look) } },
        )
        camera = provider.bindToLifecycle(life, lens, streams.seenIn(view.width, view.height, view.display.rotation))
    }

    /** From here on [events] are told. Apart from the constructor, so that whoever is told can already close this. */
    fun start() {
        camera.cameraInfo.cameraState.observe(life, ::onState)
        life.start()
    }

    override fun take(onPhotos: (List<Bitmap>) -> Unit) =
        series?.take(onPhotos) ?: main.post { onPhotos(emptyList()) }

    override fun torch(on: Boolean) {
        if (camera.cameraInfo.hasFlashUnit()) series?.torch(on)
    }

    override fun zoomBy(factor: Float) {
        zoom?.let { camera.cameraControl.setZoomRatio(it.by(factor)) }
    }

    override fun focusAt(x: Float, y: Float) {
        val fill = view.fill
        val points = DisplayOrientedMeteringPointFactory(
            view.display ?: return,
            camera.cameraInfo,
            fill.width.toFloat(),
            fill.height.toFloat(),
        )
        val place = points.createPoint(x - fill.left, y - fill.top)
        camera.cameraControl.startFocusAndMetering(FocusMeteringAction.Builder(place).build())
    }

    override fun close() {
        if (life.isOver) return
        endSeries()
        streams.analysis.clearAnalyzer()
        life.end()
    }

    private fun onState(state: CameraState) {
        val trouble = state.error?.let { troubleOf(it.code) }
        when {
            trouble != null -> {
                endSeries()
                isBroken = trouble != CameraTrouble.IN_USE
                events.onTrouble(trouble)
            }
            state.type == CameraState.Type.OPEN && series == null -> begin()
        }
    }

    private fun begin() {
        camera.cameraControl.applyCamera2InteropAsync { repeatingCaptureCallback = exposure }
        series = PhotoSeries(CameraLens(camera, streams.capture, worker, main), main, events::onTorch)
        val zoom = zoom ?: camera.cameraInfo.zoomState.value?.let { Zoom(it.minZoomRatio, it.maxZoomRatio) }
        this.zoom = zoom
        zoom?.let { camera.cameraControl.setZoomRatio(it.ratio) }
        events.onReady(camera.cameraInfo.hasFlashUnit())
    }

    private fun endSeries() {
        series?.close()
        series = null
    }
}
