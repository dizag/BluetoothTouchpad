package io.github.dizag.trackpad.skin

import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.locks.LockSupport

/** Wakes the thread that draws now. One for the whole app, so what wakes need not know the surface. Any thread. */
class Waker {
    private val attached = AtomicReference<Thread?>()

    fun attach(thread: Thread) = attached.set(thread)

    /** Does nothing if another thread is attached by now. */
    fun detach(thread: Thread) {
        attached.compareAndSet(thread, null)
    }

    /** Never waits. A thread that is awake does not sleep the next time instead. */
    fun wake() = LockSupport.unpark(attached.get())
}
