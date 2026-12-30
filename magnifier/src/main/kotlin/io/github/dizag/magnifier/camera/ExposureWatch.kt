package io.github.dizag.magnifier.camera

import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult

/** Remembers how the latest frame was exposed. The camera writes it on its thread, the frames are measured on another. */
class ExposureWatch : CameraCaptureSession.CaptureCallback() {
    /** Null until the first frame, and always on a camera that does not tell. */
    @Volatile
    var latest: Exposure? = null
        private set

    override fun onCaptureCompleted(session: CameraCaptureSession, request: CaptureRequest, result: TotalCaptureResult) {
        val timeNs = result.get(CaptureResult.SENSOR_EXPOSURE_TIME)
        val sensitivity = result.get(CaptureResult.SENSOR_SENSITIVITY)
        latest = if (timeNs == null || sensitivity == null) null else Exposure(timeNs, sensitivity * boost(result) / PLAIN)
    }

    /** Some cameras make the picture brighter once more after the sensor. */
    private fun boost(result: CaptureResult): Int = result.get(CaptureResult.CONTROL_POST_RAW_SENSITIVITY_BOOST) ?: PLAIN

    private companion object {
        /** Percent: no boost. */
        const val PLAIN = 100
    }
}
