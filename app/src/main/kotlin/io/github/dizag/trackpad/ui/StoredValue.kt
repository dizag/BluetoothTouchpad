package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.ports.Refreshed
import java.util.concurrent.Executor

/**
 * What [read] finds, for the screens: read on [queue] at every [refresh] and whenever a screen
 * starts to follow it, and shown on the thread of [screens]. It is [unread] until then.
 */
class StoredValue<T>(
    private val queue: TaskQueue,
    screens: Executor,
    unread: T,
    private val read: () -> T,
) : Refreshed<T> {
    private val shown = ScreenValue(screens, unread)

    override fun observe(observer: (T) -> Unit) {
        shown.observe(observer)
        refresh()
    }

    override fun stopObserving(observer: (T) -> Unit) = shown.stopObserving(observer)

    override fun refresh() = queue.post { shown.set(read()) }
}
