package io.github.dizag.magnifier.camera

import android.util.Rational
import android.util.Size
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import io.github.dizag.magnifier.ocr.LONGEST_SIDE

/** The three pictures that the camera gives at once: for the screen, for measuring and for the photo. */
class CameraStreams(rotation: Int) {
    val preview: Preview = Preview.Builder().setTargetRotation(rotation).build()

    val analysis: ImageAnalysis = ImageAnalysis.Builder()
        .setTargetRotation(rotation)
        .setResolutionSelector(about(MEASURED))
        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
        .build()

    val capture: ImageCapture = ImageCapture.Builder()
        .setTargetRotation(rotation)
        .setResolutionSelector(about(PHOTO))
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
        .setFlashMode(ImageCapture.FLASH_MODE_OFF)
        .build()

    /** All three cut to what a view of this size shows. */
    fun seenIn(width: Int, height: Int, rotation: Int): UseCaseGroup = UseCaseGroup.Builder()
        .setViewPort(ViewPort.Builder(Rational(width, height), rotation).setScaleType(ViewPort.FILL_CENTER).build())
        .addUseCase(preview)
        .addUseCase(analysis)
        .addUseCase(capture)
        .build()

    private fun about(size: Size) = ResolutionSelector.Builder()
        .setResolutionStrategy(ResolutionStrategy(size, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
        .build()

    private companion object {
        /** Large enough for letters to have edges, small enough to be measured ten times a second. */
        val MEASURED = Size(1280, 960)

        val PHOTO = Size(LONGEST_SIDE, LONGEST_SIDE * 3 / 4)
    }
}
