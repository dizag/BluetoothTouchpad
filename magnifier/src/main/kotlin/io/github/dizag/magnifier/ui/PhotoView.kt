package io.github.dizag.magnifier.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.AttributeSet
import android.widget.ImageView

/** The photo of the page, which the fingers can enlarge inside its own place. */
class PhotoView @JvmOverloads constructor(context: Context, attributes: AttributeSet? = null) :
    ImageView(context, attributes) {
    private var photo: Bitmap? = null
    private var enlargement = whole()

    init {
        scaleType = ScaleType.MATRIX
        PhotoTouch(context, ::change).listenOn(this)
    }

    /** A new photo is seen whole. The same one stays as the person has enlarged it. */
    fun show(photo: Bitmap?) {
        if (photo === this.photo) return
        this.photo = photo
        setImageBitmap(photo)
        showWhole()
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        showWhole()
    }

    private fun showWhole() {
        enlargement = whole()
        placePhoto()
    }

    private fun whole() =
        Enlargement(width, height, drawable?.intrinsicWidth ?: 0, drawable?.intrinsicHeight ?: 0)

    private fun change(step: Enlargement.() -> Unit) {
        enlargement.step()
        placePhoto()
    }

    private fun placePhoto() {
        imageMatrix = Matrix().apply {
            setScale(enlargement.scale, enlargement.scale)
            postTranslate(enlargement.left, enlargement.top)
        }
    }
}
