package io.github.dizag.magnifier.camera

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry

/** One opening of the camera. The camera is bound to it and not to the screen, so it is let go exactly at [end]. */
class CameraLife : LifecycleOwner {
    private val registry = LifecycleRegistry(this)

    val isOver: Boolean
        get() = registry.currentState == Lifecycle.State.DESTROYED

    override fun getLifecycle(): Lifecycle = registry

    fun start() = registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

    fun end() = registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
}
