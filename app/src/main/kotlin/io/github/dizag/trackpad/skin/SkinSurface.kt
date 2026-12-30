package io.github.dizag.trackpad.skin

import android.content.Context
import android.os.Process
import android.util.AttributeSet
import android.view.SurfaceHolder
import android.view.SurfaceView

/** A little below the threads of the screen and of the touches. */
private const val PRIORITY = 5 * Process.THREAD_PRIORITY_LESS_FAVORABLE

/** The frame in progress must end before the surface goes; one that hangs is not waited for. */
private const val LONGEST_WAIT_MS = 250L

/**
 * Where the skin is drawn, by a thread that is there only while there is a scene, a surface,
 * and somebody to see it. It lies under the [io.github.dizag.trackpad.ui.TrackpadView] and has
 * its size, so a place in dp is the same in both.
 */
class SkinSurface(context: Context, attrs: AttributeSet?) : SurfaceView(context, attrs) {
    private val pxPerDp = resources.displayMetrics.density
    private var scene: SkinScene? = null

    /** The size in dp; null while there is no surface. */
    private var size: Size? = null
    private var seen = false
    private var drawing: Drawing? = null

    private class Size(val width: Float, val height: Float)

    init {
        holder.addCallback(
            object : SurfaceHolder.Callback {
                // The size comes right after this.
                override fun surfaceCreated(holder: SurfaceHolder) = Unit

                override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                    size = Size(width / pxPerDp, height / pxPerDp)
                    restart()
                }

                override fun surfaceDestroyed(holder: SurfaceHolder) {
                    size = null
                    restart()
                    drawing?.awaitEnd(LONGEST_WAIT_MS)
                }
            },
        )
    }

    /** Null leaves no surface and no thread. */
    fun show(scene: SkinScene?) {
        this.scene = scene
        visibility = if (scene == null) GONE else VISIBLE
        restart()
    }

    /** The surface stays when a parent is hidden, as behind the panels of keys, so drawing is stopped here. */
    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible == seen) return
        seen = isVisible
        restart()
    }

    private fun restart() {
        drawing?.stop()
        val scene = scene ?: return
        val size = size ?: return
        if (!seen) return
        drawing = scene.threads.start(
            prepare = {
                Process.setThreadPriority(PRIORITY)
                scene.resize(size.width, size.height)
            },
            frame = { seconds -> draw(scene, seconds) },
        )
    }

    /**
     * The canvas is taken before the scene looks at the touch and the sound: taking it may wait
     * for a lock, and that can use up a wake that came meanwhile.
     */
    private fun draw(scene: SkinScene, seconds: Float): Boolean {
        val canvas = holder.lockHardwareCanvas() ?: return true
        try {
            val moving = scene.step(seconds)
            canvas.scale(pxPerDp, pxPerDp)
            scene.draw(canvas)
            return moving
        } finally {
            holder.unlockCanvasAndPost(canvas)
        }
    }
}
