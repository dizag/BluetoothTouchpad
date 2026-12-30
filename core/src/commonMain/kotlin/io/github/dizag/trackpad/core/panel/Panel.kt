package io.github.dizag.trackpad.core.panel

/** What fills the screen under the strip. */
enum class PanelId { TRACKPAD, ARROWS, NUMBERS, LETTERS }

/** What a panel's keys keep between a finger going down and up. */
fun interface PanelInput {
    /** Forgets it. The caller has already let the output's keys go. */
    fun clear()
}

/** What a panel has down on the computer. */
fun interface PanelHold {
    /** Lets go of it there and forgets it, so that nothing is shown as on. */
    fun letGo()
}

/**
 * Which panel is shown; [onLeave] lets go of what the one shown holds, and comes before that one
 * is replaced.
 */
class PanelSwitch(
    private val onLeave: () -> Unit,
    private val onChange: (PanelId) -> Unit,
) {
    var current = PanelId.TRACKPAD
        private set

    /** The button of the panel shown goes back to the trackpad. */
    fun tap(p: PanelId) = show(if (p == current) PanelId.TRACKPAD else p)

    fun backToTrackpad() = show(PanelId.TRACKPAD)

    /** Lets go of what the keys of the panel shown hold; the panel stays. */
    fun letGo() {
        if (current != PanelId.TRACKPAD) onLeave()
    }

    fun show(next: PanelId) {
        if (next == current) return
        onLeave()
        current = next
        onChange(next)
    }
}
