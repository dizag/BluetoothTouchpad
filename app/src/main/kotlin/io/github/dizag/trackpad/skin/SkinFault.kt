package io.github.dizag.trackpad.skin

import java.util.concurrent.atomic.AtomicBoolean

/**
 * The first error of the skin turns it off for good. Any thread may tell of one. Only the
 * kind of the error is reported, so no sound or touch gets into a log.
 */
class SkinFault(private val report: (String) -> Unit, private val onFailed: () -> Unit) {
    private val hit = AtomicBoolean()

    val failed: Boolean get() = hit.get()

    fun hit(e: Throwable) {
        if (!hit.compareAndSet(false, true)) return
        report(e.javaClass.simpleName)
        onFailed()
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
