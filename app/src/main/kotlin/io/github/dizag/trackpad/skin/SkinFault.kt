package io.github.dizag.trackpad.skin

import java.util.concurrent.atomic.AtomicBoolean

/**
 * The first error of the skin turns it off for good. Any thread may tell of one. Only the
 * kind of the error is reported, so no sound or touch gets into a log. [report] and [onFailed]
 * may run on any thread and must not wait. What they throw is dropped: it has no way out that
 * would not break the touches or the recording.
 */
class SkinFault(private val report: (String) -> Unit, private val onFailed: () -> Unit) {
    private val hit = AtomicBoolean()

    val failed: Boolean get() = hit.get()

    fun hit(e: Throwable) {
        if (!hit.compareAndSet(false, true)) return
        contained { report(e.javaClass.simpleName) }
        contained(onFailed)
    }

    /** Each callback on its own, so that the second runs even if the first fails. */
    private inline fun contained(callback: () -> Unit) {
        try {
            callback()
        } catch (_: Throwable) {
            // Nowhere to tell of it.
        }
    }
}

/**
 * Makes a call into the skin from a path that must go on whatever the skin does. Null if the
 * skin has failed, before or now. Inline, so that nothing is allocated on that path.
 */
internal inline fun <T> SkinFault.guarded(call: () -> T): T? {
    if (failed) return null
    return try {
        call()
    } catch (e: Throwable) {
        hit(e)
        null
    }
}
