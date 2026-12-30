package io.github.dizag.trackpad.core.motion

/** What a computer makes of the wheel. [reversed]: it turns the direction around by itself. */
enum class HostWheel(val reversed: Boolean) {
    /** Every unit scrolls as far. */
    EVEN(reversed = false),

    /** macOS speeds the wheel up, and each step is a jump of the page. */
    MAC(reversed = true),

    /** macOS that has read the wheel's resolution, so that a unit is a small part of a step. */
    FINER_MAC(reversed = true),
}
