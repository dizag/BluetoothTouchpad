package io.github.dizag.trackpad.core.panel

/** What fills the screen under the strip. */
enum class PanelId { TRACKPAD, ARROWS, NUMBERS }

/** What a panel's keys keep between a finger going down and up. */
fun interface PanelInput {
    /** Forgets it. The caller has already let the output's keys go. */
    fun clear()
}

/** Which panel is shown; [onLeave] comes before the one being left is replaced. */
class PanelSwitch(
    private val onLeave: () -> Unit,
    private val onChange: (PanelId) -> Unit,
) {
    var current = PanelId.TRACKPAD
        private set

    /** The button of the panel shown goes back to the trackpad. */
    fun tap(p: PanelId) {
        val next = if (p == current) PanelId.TRACKPAD else p
        if (next == current) return
        onLeave()
        current = next
        onChange(next)
    }
}
