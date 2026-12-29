package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.MouseButton

/**
 * The single way to the computer. Decides the order: batches, button changes and held keys go
 * first in, first out; movement overtakes everything except a waiting button change.
 */
class Output(
    link: HidLink,
    private val scheduler: Scheduler,
    keyIntervalMs: Long = 8,
) : PointerOut, KeyOut, HeldKeys, Releasable {
    private sealed interface Event {
        class Button(val button: MouseButton, val down: Boolean) : Event {
            val motionAfter = Motion()
        }

        class Hold(val report: HidReport.Keyboard) : Event

        class Typing(val batch: TypingBatch) : Event
    }

    private val computer = Computer(link, scheduler, keyIntervalMs)
    private val wakeup = Wakeup(scheduler, ::pump)
    private val held = Held()
    private val queue = ArrayDeque<Event>()

    /** Movement that no button change is ahead of. */
    private var motion = Motion()
    private var buttons = 0

    private val buttonRelease = ReleaseRetry(
        scheduler,
        keyIntervalMs,
        isStuck = { computer.hasButtonsDownBeyond(buttons) },
        readyAtMs = { Long.MIN_VALUE },
        resend = { computer.send(HidReport.Mouse(buttons, 0, 0, 0, 0)) },
        afterAttempt = ::wake,
    )
    private val keyRelease = ReleaseRetry(
        scheduler,
        keyIntervalMs,
        isStuck = { computer.hasKeysDownBeyond(held.report()) },
        readyAtMs = { computer.keyReadyAtMs },
        resend = { computer.send(held.report()) },
        afterAttempt = ::wake,
    )

    override fun move(dx: Int, dy: Int) {
        latestMotion().move(dx, dy)
        wake()
    }

    override fun wheel(v: Int, h: Int) {
        latestMotion().scroll(v, h)
        wake()
    }

    override fun button(b: MouseButton, down: Boolean) = enqueue(Event.Button(b, down))

    override fun submit(batch: List<KeyStep>, onDone: (completed: Boolean) -> Unit) {
        held.clear()
        enqueue(Event.Typing(TypingBatch(batch, onDone, computer, keyRelease, scheduler)))
    }

    override fun key(usage: Int, down: Boolean, withMods: Int): Boolean {
        if (down && isTyping()) return false
        val changed = held.key(usage, down, withMods)
        if (changed) enqueue(Event.Hold(held.report()))
        return changed
    }

    override fun mod(mod: Int, down: Boolean): Boolean {
        if (down && isTyping()) return false
        val changed = held.mod(mod, down)
        if (changed) enqueue(Event.Hold(held.report()))
        return changed
    }

    override fun releaseAll() {
        val dropped = reset()
        computer.releaseHeld()
        buttonRelease.startIfStuck()
        keyRelease.startIfStuck()
        dropped.forEach { it.drop() }
    }

    override fun letGo() {
        queue.removeAll { it !is Event.Typing }
        held.clear()
        motion = Motion()
        buttons = 0
        buttonRelease.cancel()
        computer.releaseButtons()
        buttonRelease.startIfStuck()
        // A batch clears the keyboard itself, and may be in the middle of a key or waiting for a retry.
        if (!isTyping()) {
            keyRelease.cancel()
            computer.releaseKeys()
            keyRelease.startIfStuck()
        }
    }

    override fun linkLost() {
        val dropped = reset()
        computer.forget()
        dropped.forEach { it.drop() }
    }

    private fun reset(): List<TypingBatch> {
        val dropped = queue.filterIsInstance<Event.Typing>().map { it.batch }
        wakeup.cancel()
        buttonRelease.cancel()
        keyRelease.cancel()
        queue.clear()
        held.clear()
        motion = Motion()
        buttons = 0
        return dropped
    }

    private fun isTyping() = queue.any { it is Event.Typing }

    private fun latestMotion(): Motion =
        (queue.lastOrNull { it is Event.Button } as Event.Button?)?.motionAfter ?: motion

    private fun enqueue(event: Event) {
        queue.add(event)
        wake()
    }

    private fun wake() = wakeup.at(scheduler.nowMs())

    private fun pump() {
        sendMotion()
        while (true) {
            when (val event = queue.firstOrNull() ?: return) {
                is Event.Button -> {
                    queue.removeFirst()
                    buttons = if (event.down) buttons or event.button.bit else buttons and event.button.bit.inv()
                    if (!computer.send(HidReport.Mouse(buttons, 0, 0, 0, 0))) buttonRelease.startIfStuck()
                    motion = event.motionAfter
                    sendMotion()
                }
                is Event.Hold -> {
                    if (scheduler.nowMs() < computer.keyReadyAtMs) return wakeup.at(computer.keyReadyAtMs)
                    queue.removeFirst()
                    if (!computer.send(event.report)) keyRelease.startIfStuck()
                }
                is Event.Typing -> when (val progress = event.batch.advance()) {
                    is TypingBatch.Progress.ResumeAt -> return wakeup.at(progress.timeMs)
                    TypingBatch.Progress.Blocked -> return
                    TypingBatch.Progress.Over -> {
                        queue.removeFirst()
                        // The callback may change the queue, so it goes last and the rest runs later.
                        wake()
                        return event.batch.finish()
                    }
                }
            }
        }
    }

    private fun sendMotion() {
        while (true) {
            computer.send(motion.take(buttons) ?: return)
        }
    }
}
