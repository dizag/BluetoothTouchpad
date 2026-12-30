package io.github.dizag.magnifier.core.reading

/**
 * Says whether the torch should be on. It comes on by itself after [darkForMs] of darkness. From then on the light of the
 * frames is its own and is not judged, so it stays on until the next page. What was done by hand wins until [reset].
 */
class TorchPolicy(darkForMs: Long = AimingLimits.DARK_FOR_MS) {
    private val darkness = HeldFor(darkForMs)
    private var litByDarkness = false
    private var byHand: Boolean? = null

    /** Whether the torch should be on now. */
    fun onFrame(look: FrameLook): Boolean {
        byHand?.let { return it }
        if (!litByDarkness) litByDarkness = darkness.onFrame(look.timeMs, look.light < AimingLimits.DARK_BELOW)
        return litByDarkness
    }

    fun setByHand(on: Boolean) {
        byHand = on
    }

    /** The next page is aimed at, perhaps in another place. What was done by hand still holds. */
    fun again() {
        darkness.restart()
        litByDarkness = false
    }

    /** The magnifier is opened again. */
    fun reset() {
        again()
        byHand = null
    }
}
