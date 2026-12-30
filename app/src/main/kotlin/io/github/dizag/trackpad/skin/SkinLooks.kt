package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.ports.Observed
import java.util.concurrent.Executor

/** What to show. Null in its place means no skin at all. */
data class SkinLook(val background: Background, val showVoice: Boolean) {
    val showGrid: Boolean get() = background != Background.PLAIN
}

fun lookFor(settings: SkinSettings, motionAllowed: Boolean, failed: Boolean): SkinLook? {
    val look = SkinLook(settings.background, settings.showVoice)
    val plain = !look.showGrid && !look.showVoice
    return if (plain || failed || !motionAllowed) null else look
}

/**
 * Looks again whenever somebody starts to follow it, when motion is allowed or not, and at
 * [lookAgain]. [motion] is followed only while somebody could be shown a skin. Used on the
 * thread of [screens], except for [look] and [lookAgain].
 */
class SkinLooks(
    private val settings: () -> SkinSettings,
    private val motion: Observed<Boolean>,
    private val failed: () -> Boolean,
    private val screens: Executor,
) : Observed<SkinLook?> {
    /** The present one. Any thread. */
    @Volatile
    var look: SkinLook? = null
        private set

    private val observers = mutableSetOf<(SkinLook?) -> Unit>()
    private var followsMotion = false
    private var motionAllowed = false
    private val onMotion: (Boolean) -> Unit = {
        motionAllowed = it
        update(settings())
    }

    override fun observe(observer: (SkinLook?) -> Unit) {
        refresh(followed = true)
        observers += observer
        observer(look)
    }

    override fun stopObserving(observer: (SkinLook?) -> Unit) {
        observers -= observer
        if (observers.isEmpty()) followMotion(false)
    }

    /** After a failure. Any thread; does not wait. */
    fun lookAgain() = screens.execute { refresh(followed = observers.isNotEmpty()) }

    private fun refresh(followed: Boolean) {
        val settings = settings()
        followMotion(followed && lookFor(settings, motionAllowed = true, failed()) != null)
        update(settings)
    }

    private fun update(settings: SkinSettings) {
        val next = lookFor(settings, motionAllowed, failed())
        if (next == look) return
        look = next
        observers.forEach { it(next) }
    }

    /** [motion] answers at once, from within. */
    private fun followMotion(wanted: Boolean) {
        if (wanted == followsMotion) return
        followsMotion = wanted
        if (wanted) motion.observe(onMotion) else motion.stopObserving(onMotion)
    }
}
