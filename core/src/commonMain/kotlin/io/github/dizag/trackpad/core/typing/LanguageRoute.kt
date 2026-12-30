package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.profile.LanguageSwitch

/**
 * What goes around a text in one language: [before] it and [after] it. [leaves] is the language the
 * computer is then in, or null if nothing can be said about it.
 */
internal data class LanguageRoute(
    val before: List<KeyStep>,
    val after: List<KeyStep>,
    val leaves: Language?,
)

/** The computer takes a moment to change its language. */
private const val SWITCH_PAUSE_MS = 120L

/** The way to [target] and back to the [usual] language, [current] being where it is thought to be now. */
internal fun LanguageSwitch.route(
    target: Language,
    current: Language,
    usual: Language,
): LanguageRoute = when (this) {
    LanguageSwitch.Manual -> NO_ROUTE
    is LanguageSwitch.Toggle -> LanguageRoute(
        before = if (current != target) switchSteps(stroke) else emptyList(),
        after = if (usual != target) listOf(KeyStep.Tap(stroke)) else emptyList(),
        leaves = usual,
    )
    is LanguageSwitch.Direct -> directRoute(target, usual)
}

private val NO_ROUTE = LanguageRoute(emptyList(), emptyList(), null)

/**
 * A combination of its own does nothing if its language is already on, so it is always sent, whatever
 * the guess. Without a combination back from Bulgarian there is no way to the other language: the
 * owner switches by hand.
 */
private fun LanguageSwitch.Direct.directRoute(
    target: Language,
    usual: Language,
): LanguageRoute {
    val there = strokeTo(target) ?: return NO_ROUTE
    val wayBack = if (usual != target) strokeTo(usual) else null
    return LanguageRoute(
        before = switchSteps(there),
        after = listOfNotNull(wayBack?.let { KeyStep.Tap(it) }),
        leaves = if (wayBack != null) usual else target,
    )
}

private fun LanguageSwitch.Direct.strokeTo(language: Language): KeyStroke? = when (language) {
    Language.BULGARIAN -> toBulgarian
    Language.OTHER -> back
}

private fun switchSteps(stroke: KeyStroke) =
    listOf(KeyStep.Tap(stroke), KeyStep.Pause(SWITCH_PAUSE_MS))
