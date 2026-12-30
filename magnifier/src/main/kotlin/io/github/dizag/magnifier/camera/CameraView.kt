package io.github.dizag.magnifier.camera

import android.content.Context
import android.util.AttributeSet
import android.util.Size
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest

/** Shows the picture of the camera over the whole view. What does not fit is cut off at the sides. */
class CameraView @JvmOverloads constructor(context: Context, attributes: AttributeSet? = null) :
    ViewGroup(context, attributes), Preview.SurfaceProvider {
    private val executor = context.mainExecutor
    private val surface = SurfaceView(context)
    private var request: SurfaceRequest? = null
    private var isProvided = false

    /** The picture as it is seen, turned to the screen. */
    private var picture: Size? = null

    /** Where the whole picture lies, also the part that is cut off. */
    val fill: Fill
        get() = picture?.let { Fill.of(width, height, it.width, it.height) } ?: Fill(0, 0, width, height)

    init {
        addView(surface)
        surface.holder.addCallback(Surfaces())
    }

    /** At once if the view is on the screen and has a size, otherwise when it does. */
    fun whenLaidOut(block: () -> Unit) {
        if (isReady()) return block()
        addOnLayoutChangeListener(object : OnLayoutChangeListener {
            override fun onLayoutChange(v: View, l: Int, t: Int, r: Int, b: Int, ol: Int, ot: Int, or: Int, ob: Int) {
                if (!isReady()) return
                removeOnLayoutChangeListener(this)
                block()
            }
        })
    }

    private fun isReady() = isAttachedToWindow && width > 0 && height > 0

    /** Called on the main thread. */
    override fun onSurfaceRequested(request: SurfaceRequest) {
        this.request?.willNotProvideSurface()
        this.request = request
        isProvided = false
        val size = request.resolution
        request.setTransformationInfoListener(executor) { info ->
            if (this.request === request) show(if (info.rotationDegrees % 180 == 0) size else Size(size.height, size.width))
        }
        surface.holder.setFixedSize(size.width, size.height)
        val frame = surface.holder.surfaceFrame
        provide(surface.holder, frame.width(), frame.height())
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(
            getDefaultSize(suggestedMinimumWidth, widthMeasureSpec),
            getDefaultSize(suggestedMinimumHeight, heightMeasureSpec),
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val fill = fill
        surface.measure(exactly(fill.width), exactly(fill.height))
        surface.layout(fill.left, fill.top, fill.left + fill.width, fill.top + fill.height)
    }

    private fun exactly(size: Int) = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)

    private fun show(picture: Size) {
        if (this.picture == picture) return
        this.picture = picture
        requestLayout()
    }

    /** The camera takes only a surface of the size that it asked for. */
    private fun provide(holder: SurfaceHolder, width: Int, height: Int) {
        val request = request ?: return
        if (isProvided || !holder.surface.isValid || request.resolution != Size(width, height)) return
        isProvided = true
        request.provideSurface(holder.surface, executor) {}
    }

    private inner class Surfaces : SurfaceHolder.Callback {
        /** A camera that still draws on the surface before this one is made to ask again. */
        override fun surfaceCreated(holder: SurfaceHolder) {
            if (isProvided) request?.invalidate()
        }

        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) =
            provide(holder, width, height)

        override fun surfaceDestroyed(holder: SurfaceHolder) = Unit
    }
}
