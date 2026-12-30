package io.github.dizag.magnifier.camera

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import io.github.dizag.magnifier.core.reading.FrameLook
import java.util.concurrent.TimeUnit

/** Measures the frames of the camera, only the part that is seen on the screen. [onLook] is called on their thread. */
class FrameWatch(
    private val exposure: () -> Exposure?,
    private val meter: FrameMeter = FrameMeter(),
    private val onLook: (FrameLook) -> Unit,
) : ImageAnalysis.Analyzer {
    override fun analyze(image: ImageProxy) = image.use {
        val timeMs = TimeUnit.NANOSECONDS.toMillis(it.imageInfo.timestamp)
        if (meter.isDue(timeMs)) onLook(meter.look(timeMs, it.seen(), exposure()))
    }

    /** The first plane of a frame is its brightness. */
    private fun ImageProxy.seen(): GreyFrame {
        val plane = planes.first()
        return greyFrame(plane.buffer, plane.rowStride, cropRect.left, cropRect.top, cropRect.width(), cropRect.height())
    }
}
