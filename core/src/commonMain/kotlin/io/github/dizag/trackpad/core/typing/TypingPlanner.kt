package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.layout.Layouts
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.ComputerProfile

/** A text as key steps. [typed] counts the characters that reach the computer. */
internal class TypingPlan(
    val steps: List<KeyStep>,
    val typed: Int,
    val skipped: String,
    val leaves: Language?,
)

/** Says which keys put a text on a computer with a given profile. */
internal class TypingPlanner(
    private val capsLock: () -> Boolean,
    private val newLine: () -> KeyStroke,
) {
    /** [erase] characters are deleted before the text. */
    fun plan(text: String, profile: ComputerProfile, erase: Int = 0): TypingPlan {
        val layout = Layouts.get(profile.layout)
        // A computer that switches with Caps Lock does not use it for capitals.
        val capitals = capsLock() && !profile.switch.usesCapsLock()
        val strokes = mutableListOf<KeyStroke>()
        val skipped = StringBuilder()
        text.split('\n').forEachIndexed { index, line ->
            if (index > 0) strokes += newLine()
            val encoded = layout.encode(line, capitals)
            strokes += encoded.strokes
            skipped.append(encoded.skipped)
        }
        val route = profile.switch.route(profile.current, profile.usual)
        return TypingPlan(
            steps = erase(erase) + route.before + strokes.map { KeyStep.Tap(it) } + route.after,
            typed = strokes.size,
            skipped = skipped.toString(),
            leaves = route.leaves,
        )
    }

    fun erase(count: Int): List<KeyStep> = List(count) { KeyStep.Tap(KeyStroke(Keys.BACKSPACE)) }

    private fun LanguageSwitch.usesCapsLock(): Boolean =
        this is LanguageSwitch.Toggle && stroke.usage == Keys.CAPS_LOCK
}
