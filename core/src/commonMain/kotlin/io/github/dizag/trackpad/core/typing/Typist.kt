package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.Language

/** How a text went; [skipped] are the characters the layout has no key for. */
data class TypeResult(val completed: Boolean, val skipped: String)

/** Puts a text on the computer; onDone is called once, maybe before type returns. */
fun interface TextTyping {
    fun type(text: String, language: Language, onDone: (TypeResult) -> Unit)
}

/** Types text on the computer, one batch at a time, and takes the last one back. */
class Typist(
    private val out: KeyOut,
    private val profile: () -> ComputerProfile,
    private val saveLanguage: (HostId, Language) -> Unit,
    capsLock: () -> Boolean,
    newLine: () -> KeyStroke,
) : TextTyping, CaretListener {
    private val planner = TypingPlanner(capsLock, newLine)
    private val turns = Turns()
    private val last = LastDictation()

    /** False while a text is typed or taken back, or waits for that. */
    val isIdle: Boolean get() = turns.isIdle

    override fun type(text: String, language: Language, onDone: (TypeResult) -> Unit) = turns.add(
        Turn(
            start = { over -> send(text, language, profile(), erase = 0, over, onDone) },
            drop = { onDone(TypeResult(completed = false, skipped = "")) },
        ),
    )

    /** Presses [stroke] in its turn. It takes the caret away from the last dictation. */
    fun press(stroke: KeyStroke, onDone: (completed: Boolean) -> Unit) = turns.add(
        Turn(
            start = { over ->
                last.caretMoved()
                out.submit(listOf(KeyStep.Tap(stroke))) { completed -> over(completed) { onDone(completed) } }
            },
            drop = { onDone(false) },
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
                    send(dictation.text, dictation.language, guess, erase = dictation.typed, over) {}
                },
                drop = {},
            ),
        )
        return true
    }

    override fun caretMoved() = last.caretMoved()

    private fun send(
        text: String,
        language: Language,
        target: ComputerProfile,
        erase: Int,
        over: TurnOver,
        onDone: (TypeResult) -> Unit,
    ) {
        val plan = planner.plan(text, language, target, erase)
        if (plan.typed == 0) {
            return over(true) { onDone(TypeResult(completed = true, plan.skipped)) }
        }
        last.started()
        var sent = 0
        out.submit(plan.steps, onSent = { sent = it }) { completed ->
            last.ended(Dictation(text, language, plan.typed).takeIf { completed })
            // Also when cut short; the computer may be gone by then, so it is named.
            plan.languageAfter(sent)?.let { saveLanguage(target.id, it) }
            over(completed) { onDone(TypeResult(completed, plan.skipped)) }
        }
    }

    private fun Language.other(): Language =
        if (this == Language.BULGARIAN) Language.OTHER else Language.BULGARIAN
}
