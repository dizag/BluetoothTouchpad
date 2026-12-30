package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.profile.takesCapsLock

/** A text as key steps. [typed] counts the characters that reach the computer. */
internal class TypingPlan(
    val steps: List<KeyStep>,
    val typed: Int,
    val skipped: String,
    private val languages: PlannedLanguages?,
) {
    /** The computer's language once [sent] of the [steps] are sent, or null if it is not known. */
    fun languageAfter(sent: Int): Language? = languages?.run {
        when {
            sent >= steps.size -> after
            sent > switchAt -> during
            else -> before
        }
    }
}

/** The computer's language along a plan; the step [switchAt] is where it changes to [during]. */
internal class PlannedLanguages(
    val before: Language,
    val switchAt: Int,
    val during: Language,
    val after: Language,
)

/** Says which keys put a text on a computer with a given profile. */
internal class TypingPlanner(
    private val capsLock: () -> Boolean,
    private val newLine: () -> KeyStroke,
) {
    /** [erase] characters are deleted before the text. */
    fun plan(
        text: String,
        language: Language,
        profile: ComputerProfile,
        erase: Int = 0,
    ): TypingPlan {
        val encoder = profile.encoderFor(language)
        val capitals = capsLock() && !profile.switch.takesCapsLock()
        val strokes = mutableListOf<KeyStroke>()
        val skipped = StringBuilder()
        var typed = 0
        text.split('\n').forEachIndexed { index, line ->
            if (index > 0) {
                strokes += newLine()
                typed++
            }
            val encoded = encoder.encode(line, capitals)
            strokes += encoded.strokes
            typed += encoded.typed
            skipped.append(encoded.skipped)
        }
        val route = profile.switch.route(language, profile.current, profile.usual)
        return TypingPlan(
            steps = erase(erase) + route.before + strokes.map { KeyStep.Tap(it) } + route.after,
            typed = typed,
            skipped = skipped.toString(),
            languages = route.leaves?.let {
                PlannedLanguages(before = profile.current, switchAt = erase, during = language, after = it)
            },
        )
    }

    fun erase(count: Int): List<KeyStep> = List(count) { KeyStep.Tap(KeyStroke(Keys.BACKSPACE)) }
}
