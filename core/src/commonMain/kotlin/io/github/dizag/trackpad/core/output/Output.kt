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
) : PointerOut, KeyOut, HeldKeys {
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
        enqueue(Event.Typing(TypingBatch(batch, onDone, computer, scheduler)))
    }

    override fun key(usage: Int, down: Boolean) {
        if (down && isTyping()) return
        if (held.key(usage, down)) enqueue(Event.Hold(held.report()))
    }

    override fun mod(mod: Int, down: Boolean) {
        if (down && isTyping()) return
        if (held.mod(mod, down)) enqueue(Event.Hold(held.report()))
    }

    /** Drops everything waiting and lets go of everything down, without waiting for the scheduler. */
    fun releaseAll() {
        val dropped = reset()
        computer.releaseHeld()
        dropped.forEach { it.drop() }
    }

    /** Like [releaseAll], but there is nobody left to send to. */
    fun linkLost() {
        val dropped = reset()
        computer.forget()
        dropped.forEach { it.drop() }
    }

    private fun reset(): List<TypingBatch> {
        val dropped = queue.filterIsInstance<Event.Typing>().map { it.batch }
        wakeup.cancel()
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
                    computer.send(HidReport.Mouse(buttons, 0, 0, 0, 0))
                    motion = event.motionAfter
                    sendMotion()
                }
                is Event.Hold -> {
                    if (scheduler.nowMs() < computer.keyReadyAtMs) return wakeup.at(computer.keyReadyAtMs)
                    queue.removeFirst()
                    computer.send(event.report)
                }
                is Event.Typing -> {
                    val resumeAtMs = event.batch.advance()
                    if (resumeAtMs != null) return wakeup.at(resumeAtMs)
                    queue.removeFirst()
                    // The callback may change the queue, so it goes last and the rest runs later.
                    wake()
                    return event.batch.finish()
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
