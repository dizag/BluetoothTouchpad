package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.MouseButton

/**
 * The single way to the computer. Decides the order: batches, button changes and held keys go
 * first in, first out, each after the movement made before it; movement overtakes everything except
 * a waiting button change.
 *
 * Everything shares one pace, a report per [intervalMs]: Bluetooth takes one in about 11 ms. Movement
 * is added up meanwhile, and takes turns with the keys. A typed key is two reports at once, and what
 * follows waits for both. Only a button change does not wait.
 */
class Output(
    link: HidLink,
    private val scheduler: Scheduler,
    private val intervalMs: Long = 12,
) : PointerOut, KeyOut, HeldKeys, Releasable {
    private sealed interface Event {
        class Button(val button: MouseButton, val down: Boolean) : Event {
            val motionAfter = Motion()
        }

        class Hold(val report: HidReport.Keyboard) : Event

        class Typing(val batch: TypingBatch) : Event {
            /** Whether its turn has come and the movement made before it is sent. */
            var isNext = false
        }
    }

    private val computer = Computer(link, scheduler, intervalMs)
    private val wakeup = Wakeup(scheduler, ::pump)
    private val held = Held()
    private val queue = ArrayDeque<Event>()

    /** Movement that no button change is ahead of. */
    private var motion = Motion()
    private var motionSentAtMs: Long? = null
    private var buttons = 0

    private val buttonRelease = ReleaseRetry(
        scheduler,
        intervalMs,
        isStuck = { computer.hasButtonsDownBeyond(buttons) },
        readyAtMs = { Long.MIN_VALUE },
        resend = { computer.send(HidReport.Mouse(buttons, 0, 0, 0, 0)) },
        afterAttempt = ::wake,
    )
    private val keyRelease = ReleaseRetry(
        scheduler,
        intervalMs,
        isStuck = { computer.hasKeysDownBeyond(held.report()) },
        readyAtMs = { computer.readyAtMs },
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

    override fun submit(
        batch: List<KeyStep>,
        onSent: (steps: Int) -> Unit,
        onDone: (completed: Boolean) -> Unit,
    ) {
        held.clear()
        enqueue(Event.Typing(TypingBatch(batch, onSent, onDone, computer, keyRelease, scheduler)))
    }

    override fun takesPresses(): Boolean = !isTyping()

    override fun key(usage: Int, down: Boolean, withMods: Int): Boolean =
        hold(down) { held.key(usage, down, withMods) }

    override fun mod(mod: Int, down: Boolean): Boolean = hold(down) { held.mod(mod, down) }

    private fun hold(down: Boolean, change: () -> Boolean): Boolean {
        if (down && !takesPresses()) return false
        val before = held.report()
        val changed = change()
        val now = held.report()
        // A modifier may be down with a key and by itself: then one of them changes nothing there.
        if (now != before) enqueue(Event.Hold(now))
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
                    // The button must act where the finger brought the cursor.
                    flushMotion()
                    queue.removeFirst()
                    buttons = if (event.down) buttons or event.button.bit else buttons and event.button.bit.inv()
                    if (!computer.send(HidReport.Mouse(buttons, 0, 0, 0, 0))) buttonRelease.startIfStuck()
                    motion = event.motionAfter
                    sendMotion()
                }
                is Event.Hold -> {
                    if (scheduler.nowMs() < computer.readyAtMs) return wakeup.at(computer.readyAtMs)
                    flushMotion()
                    queue.removeFirst()
                    if (!computer.send(event.report)) keyRelease.startIfStuck()
                }
                is Event.Typing -> {
                    if (!event.isNext) {
                        event.isNext = true
                        flushMotion()
                    }
                    when (val progress = event.batch.advance()) {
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
    }

    private fun sendMotion() {
        if (motion.isEmpty) return
        val dueMs = motionDueMs()
        if (scheduler.nowMs() < dueMs) return wakeup.at(dueMs)
        sendMotionReport()
        if (!motion.isEmpty) wakeup.at(motionDueMs())
    }

    /** With keys waiting, the turn after a movement is theirs. */
    private fun motionDueMs(): Long {
        val sentAtMs = motionSentAtMs
        val keysWait = when (val next = queue.firstOrNull()) {
            is Event.Hold -> true
            is Event.Typing -> next.batch.pausedUntilMs <= computer.readyAtMs
            else -> false
        }
        return if (keysWait && sentAtMs != null) {
            maxOf(computer.readyAtMs, sentAtMs + 2 * intervalMs)
        } else {
            computer.readyAtMs
        }
    }

    /** All of it at once, for what must come after it. */
    private fun flushMotion() {
        while (!motion.isEmpty) sendMotionReport()
    }

    private fun sendMotionReport() {
        val report = motion.take(buttons) ?: return
        if (computer.send(report)) motionSentAtMs = scheduler.nowMs()
    }
}
