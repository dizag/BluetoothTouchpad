package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HidReport

/**
 * One batch on its way to the computer, resumable between steps. A key goes down and up at once: the
 * link may stand still at any moment, and a computer repeats a key whose release comes late.
 */
internal class TypingBatch(
    batch: List<KeyStep>,
    private val onSent: (steps: Int) -> Unit,
    private val onDone: (completed: Boolean) -> Unit,
    private val computer: Computer,
    private val keyRelease: ReleaseRetry,
    private val scheduler: Scheduler,
) {
    sealed interface Progress {
        class ResumeAt(val timeMs: Long) : Progress

        /** Waiting for [ReleaseRetry], which wakes the queue itself. */
        data object Blocked : Progress

        data object Over : Progress
    }

    private sealed interface Action {
        class Tap(val down: HidReport.Keyboard) : Action

        class Wait(val ms: Long) : Action
    }

    private val actions = ArrayDeque<Action>()

    /** The end of the latest pause in the text. */
    var pausedUntilMs = Long.MIN_VALUE
        private set

    /** A batch never types on top of anything already down. */
    private var keyboardCleared = false
    private var releaseTried = false
    private var completed = true
    private var sent = 0

    init {
        batch.forEach { step ->
            when (step) {
                is KeyStep.Tap -> actions.add(Action.Tap(HidReport.Keyboard(step.stroke.mods, step.stroke.usage)))
                is KeyStep.Pause -> actions.add(Action.Wait(step.ms))
            }
        }
    }

    /** Does everything that is due. */
    fun advance(): Progress {
        if (!keyboardCleared) clearKeyboard()?.let { return it }
        while (true) {
            val now = scheduler.nowMs()
            if (now < pausedUntilMs) return Progress.ResumeAt(pausedUntilMs)
            when (val action = actions.firstOrNull() ?: return Progress.Over) {
                is Action.Tap -> {
                    if (now < computer.readyAtMs) return Progress.ResumeAt(computer.readyAtMs)
                    actions.removeFirst()
                    if (!computer.send(action.down)) return abort()
                    val released = computer.send(Computer.IDLE_KEYBOARD)
                    stepSent()
                    if (!released) return abort()
                }
                is Action.Wait -> {
                    actions.removeFirst()
                    pausedUntilMs = maxOf(now, computer.readyAtMs) + action.ms
                    stepSent()
                }
            }
        }
    }

    /** Reports how the batch ended. */
    fun finish() = onDone(completed)

    /** Reports that the batch will not be continued. */
    fun drop() = onDone(false)

    private fun stepSent() = onSent(++sent)

    /** Returns null once nothing is down, otherwise how the batch has to wait or end. */
    private fun clearKeyboard(): Progress? {
        while (!computer.isKeyboardIdle) {
            if (keyRelease.isPending) {
                releaseTried = true
                return Progress.Blocked
            }
            if (releaseTried) return fail()
            if (scheduler.nowMs() < computer.readyAtMs) return Progress.ResumeAt(computer.readyAtMs)
            releaseTried = true
            if (!computer.send(Computer.IDLE_KEYBOARD)) keyRelease.startIfStuck()
        }
        keyRelease.cancel()
        keyboardCleared = true
        return null
    }

    private fun abort(): Progress {
        keyRelease.startIfStuck()
        return fail()
    }

    private fun fail(): Progress {
        completed = false
        return Progress.Over
    }
}
