package io.github.dizag.magnifier.core.reading

/** Says when to take the photo: once, as soon as the picture has been sharp and still for [stillForMs]. */
class CaptureTrigger(stillForMs: Long = AimingLimits.STILL_FOR_MS) {
    private val steady = HeldFor(stillForMs)
    private var taken = false

    /** Whether to take the photo now. */
    fun onFrame(look: FrameLook): Boolean {
        val isSteady = look.sharpness >= AimingLimits.SHARP_FROM && look.movement <= AimingLimits.STILL_UP_TO
        if (taken || !steady.onFrame(look.timeMs, isSteady)) return false
        taken = true
        return true
    }

    /** The next page is aimed at. */
    fun again() {
        steady.restart()
        taken = false
    }
}
