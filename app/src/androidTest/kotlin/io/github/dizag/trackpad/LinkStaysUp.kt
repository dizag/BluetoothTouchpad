package io.github.dizag.trackpad

import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import io.github.dizag.trackpad.core.hid.LinkState
import org.junit.Assert.assertTrue

/** Waits for the link and fails if it is let go at any time during [block]. */
fun App.assertLinkStaysUp(block: () -> Unit) {
    awaitLink()
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val seen = mutableListOf<LinkState?>()
    val observer: (LinkState?) -> Unit = { seen += it }
    instrumentation.runOnMainSync { status.observe(observer) }
    block()
    instrumentation.runOnMainSync { status.stopObserving(observer) }
    assertTrue("link states: $seen", seen.all(::isUp))
}

private fun App.awaitLink() {
    val deadline = SystemClock.uptimeMillis() + 5_000
    while (!isUp(status.state) && SystemClock.uptimeMillis() < deadline) {
        SystemClock.sleep(50)
    }
    assertTrue("link state after 5 s: ${status.state}", isUp(status.state))
}

private fun isUp(state: LinkState?) =
    state == LinkState.Waiting || state is LinkState.Connecting || state is LinkState.Connected
