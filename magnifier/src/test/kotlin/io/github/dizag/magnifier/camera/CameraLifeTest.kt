package io.github.dizag.magnifier.camera

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.OnLifecycleEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CameraLifeTest {
    private val life = CameraLife()
    private val heard = mutableListOf<String>()

    /** Listens in the way CameraX does. */
    @Suppress("unused")
    private inner class Listener : LifecycleObserver {
        @OnLifecycleEvent(Lifecycle.Event.ON_START)
        fun onStart(owner: LifecycleOwner) = heard("start", owner)

        @OnLifecycleEvent(Lifecycle.Event.ON_STOP)
        fun onStop(owner: LifecycleOwner) = heard("stop", owner)

        @OnLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        fun onDestroy(owner: LifecycleOwner) = heard("destroy", owner)

        private fun heard(what: String, owner: LifecycleOwner) {
            if (owner === life) heard += what
        }
    }

    @Test
    fun theCameraWorksFromTheStartToTheEnd() {
        life.lifecycle.addObserver(Listener())
        assertEquals(emptyList(), heard)
        life.start()
        assertEquals(listOf("start"), heard)
        assertFalse(life.isOver)
        life.end()
        assertEquals(listOf("start", "stop", "destroy"), heard)
        assertTrue(life.isOver)
    }
}
