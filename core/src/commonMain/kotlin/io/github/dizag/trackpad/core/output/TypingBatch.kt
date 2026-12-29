package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HidReport

/** One batch on its way to the computer, resumable between reports. */
internal class TypingBatch(
    batch: List<KeyStep>,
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
        class Send(val report: HidReport.Keyboard) : Action

        class Wait(val ms: Long) : Action
    }

    private val actions = ArrayDeque<Action>()

    /** A batch never types on top of anything already down. */
    private var keyboardCleared = false
    private var releaseTried = false
    private var resumeAtMs = Long.MIN_VALUE
    private var completed = true

    init {
        batch.forEach { step ->
            when (step) {
                is KeyStep.Tap -> {
                    actions.add(Action.Send(HidReport.Keyboard(step.stroke.mods, step.stroke.usage)))
                    actions.add(Action.Send(Computer.IDLE_KEYBOARD))
                }
                is KeyStep.Pause -> actions.add(Action.Wait(step.ms))
            }
        }
    }

    /** Does everything that is due. */
    fun advance(): Progress {
        if (!keyboardCleared) clearKeyboard()?.let { return it }
        while (true) {
            val now = scheduler.nowMs()
            if (now < resumeAtMs) return Progress.ResumeAt(resumeAtMs)
            when (val action = actions.firstOrNull() ?: return Progress.Over) {
                is Action.Send -> {
                    if (now < computer.keyReadyAtMs) return Progress.ResumeAt(computer.keyReadyAtMs)
                    actions.removeFirst()
                    if (!computer.send(action.report)) return abort()
                }
                is Action.Wait -> {
                    actions.removeFirst()
                    resumeAtMs = maxOf(now, computer.keyReadyAtMs) + action.ms
                }
            }
        }
    }

    /** Reports how the batch ended. */
    fun finish() = onDone(completed)

    /** Reports that the batch will not be continued. */
    fun drop() = onDone(false)

    /** Returns null once nothing is down, otherwise how the batch has to wait or end. */
    private fun clearKeyboard(): Progress? {
        while (!computer.isKeyboardIdle) {
            if (keyRelease.isPending) {
                releaseTried = true
                return Progress.Blocked
            }
            if (releaseTried) return fail()
            if (scheduler.nowMs() < computer.keyReadyAtMs) return Progress.ResumeAt(computer.keyReadyAtMs)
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
