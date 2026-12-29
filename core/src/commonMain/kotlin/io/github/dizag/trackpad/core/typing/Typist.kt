package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.profile.ComputerProfile

/** How a text went; [skipped] are the characters the layout has no key for. */
data class TypeResult(val completed: Boolean, val skipped: String)

/** Types Bulgarian text on the computer, one batch at a time, and takes the last one back. */
class Typist(
    private val out: KeyOut,
    private val profile: () -> ComputerProfile,
    private val saveLanguage: (Language) -> Unit,
    capsLock: () -> Boolean,
    newLine: () -> KeyStroke,
) : CaretListener {
    private val planner = TypingPlanner(capsLock, newLine)
    private val turns = Turns()
    private val last = LastDictation()

    /** False while a text is typed or taken back, or waits for that. */
    val isIdle: Boolean get() = turns.isIdle

    fun type(text: String, onDone: (TypeResult) -> Unit) = turns.add(
        Turn(
            start = { over -> send(text, profile(), erase = 0, over, onDone) },
            drop = { onDone(TypeResult(completed = false, skipped = "")) },
        ),
    )

    /** False if there is no certain last dictation. */
    fun undo(): Boolean {
        if (!turns.isIdle) return false
        val dictation = last.take() ?: return false
        turns.add(
            Turn(
                start = { over -> out.submit(planner.erase(dictation.typed)) { over(it) {} } },
                drop = {},
            ),
        )
        return true
    }

    /** Deletes the last dictation and types it again, taking the guess to have been wrong. */
    fun retypeInOtherLanguage(): Boolean {
        if (!turns.isIdle) return false
        val dictation = last.current ?: return false
        turns.add(
            Turn(
                start = { over ->
                    val now = profile()
                    val guess = now.copy(current = now.current.other())
                    send(dictation.text, guess, erase = dictation.typed, over) {}
                },
                drop = {},
            ),
        )
        return true
    }

    override fun caretMoved() = last.caretMoved()

    /** Something else was typed after the last dictation, so it can no longer be deleted. */
    fun typedOutside() = last.caretMoved()

    private fun send(
        text: String,
        target: ComputerProfile,
        erase: Int,
        over: TurnOver,
        onDone: (TypeResult) -> Unit,
    ) {
        val plan = planner.plan(text, target, erase)
        if (plan.typed == 0) {
            return over(true) { onDone(TypeResult(completed = true, plan.skipped)) }
        }
        last.started()
        out.submit(plan.steps) { completed ->
            last.ended(Dictation(text, plan.typed).takeIf { completed })
            val leaves = plan.leaves
            if (completed && leaves != null && leaves != profile().current) saveLanguage(leaves)
            over(completed) { onDone(TypeResult(completed, plan.skipped)) }
        }
    }

    private fun Language.other(): Language =
        if (this == Language.BULGARIAN) Language.OTHER else Language.BULGARIAN
}
