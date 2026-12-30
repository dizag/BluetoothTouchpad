package io.github.dizag.magnifier.camera

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import io.github.dizag.magnifier.attempt
import io.github.dizag.magnifier.ocr.shrinking

/** The photo as [uprightPhoto] makes it, or null when that fails. The image is closed in any case. */
fun ImageProxy.unpacked(report: (String) -> Unit): Bitmap? =
    attempt("The photo was not unpacked", report) { use { it.uprightPhoto() } }

/**
 * The part of the photo that was seen on the screen, upright and no larger than the recognition needs. It is turned and
 * made smaller in one step, so that the full photo is in memory only once and not for long.
 */
private fun ImageProxy.uprightPhoto(): Bitmap {
    val whole = toBitmap()
    val seen = cropRect
    val scale = shrinking(seen.width(), seen.height())
    val change = Matrix().apply {
        postScale(scale, scale)
        postRotate(imageInfo.rotationDegrees.toFloat())
    }
    val photo = Bitmap.createBitmap(whole, seen.left, seen.top, seen.width(), seen.height(), change, true)
    if (photo !== whole) whole.recycle()
    return photo
}
