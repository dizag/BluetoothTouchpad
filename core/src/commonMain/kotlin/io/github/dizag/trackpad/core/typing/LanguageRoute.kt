package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.output.KeyStep

/**
 * What goes around a Bulgarian text: [before] it and [after] it. [leaves] is the language the
 * computer is then in, or null if nothing can be said about it.
 */
internal data class LanguageRoute(
    val before: List<KeyStep>,
    val after: List<KeyStep>,
    val leaves: Language?,
)

/** The computer takes a moment to change its language. */
private const val SWITCH_PAUSE_MS = 120L

internal fun LanguageSwitch.route(current: Language, usual: Language): LanguageRoute {
    val returns = usual != Language.BULGARIAN
    return when (this) {
        LanguageSwitch.Manual -> LanguageRoute(emptyList(), emptyList(), null)
        is LanguageSwitch.Toggle -> LanguageRoute(
            before = if (current != Language.BULGARIAN) toBulgarianSteps(stroke) else emptyList(),
            after = if (returns) listOf(KeyStep.Tap(stroke)) else emptyList(),
            leaves = usual,
        )
        // The combination does nothing if Bulgarian is already on, so when the computer is not
        // usually in Bulgarian it is sent without trusting the guess.
        is LanguageSwitch.Direct -> {
            val wayBack = back.takeIf { returns }
            LanguageRoute(
                before = if (returns || current != Language.BULGARIAN) {
                    toBulgarianSteps(toBulgarian)
                } else {
                    emptyList()
                },
                after = listOfNotNull(wayBack?.let { KeyStep.Tap(it) }),
                leaves = if (wayBack != null) usual else Language.BULGARIAN,
            )
        }
    }
}

private fun toBulgarianSteps(stroke: KeyStroke) =
    listOf(KeyStep.Tap(stroke), KeyStep.Pause(SWITCH_PAUSE_MS))
