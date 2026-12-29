package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HidReport

/** One batch on its way to the computer, resumable between reports. */
internal class TypingBatch(
    batch: List<KeyStep>,
    private val onDone: (completed: Boolean) -> Unit,
    private val computer: Computer,
    private val scheduler: Scheduler,
) {
    private sealed interface Action {
        class Send(val report: HidReport.Keyboard) : Action

        class Wait(val ms: Long) : Action
    }

    private val actions = ArrayDeque<Action>()
    private var started = false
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

    /** Does everything that is due. Returns when to come back, or null once the batch is over. */
    fun advance(): Long? {
        if (!started) {
            started = true
            // A batch never types on top of what was already held.
            if (!computer.isKeyboardIdle) actions.addFirst(Action.Send(Computer.IDLE_KEYBOARD))
        }
        while (true) {
            val now = scheduler.nowMs()
            if (now < resumeAtMs) return resumeAtMs
            when (val action = actions.firstOrNull() ?: return null) {
                is Action.Send -> {
                    if (now < computer.keyReadyAtMs) return computer.keyReadyAtMs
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

    private fun abort(): Long? {
        computer.send(Computer.IDLE_KEYBOARD)
        completed = false
        return null
    }
}
