package io.github.dizag.trackpad

import io.github.dizag.shared.TaskQueue
import io.github.dizag.trackpad.core.gesture.TouchFrame
import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.output.PointerOut
import io.github.dizag.trackpad.core.output.Releasable
import io.github.dizag.trackpad.core.session.TouchReceiver
import kotlin.test.Test
import kotlin.test.assertEquals

class CoreTouchInputTest {
    private val calls = mutableListOf<String>()
    private val posted = mutableListOf<() -> Unit>()
    private var receiversAsked = 0

    private val queue = object : TaskQueue {
        override fun post(block: () -> Unit) {
            posted.add(block)
        }
    }
    private val probe = object : LatencyProbe {
        override fun touched(eventTimeMs: Long) {
            calls.add("touched $eventTimeMs")
        }

        override fun pointer(out: PointerOut) = out
        override fun link(link: HidLink) = link
        override fun releasable(output: Releasable) = output
    }
    private val receiver = object : TouchReceiver {
        override fun onTouch(f: TouchFrame) {
            calls.add("touch ${f.timeMs}")
        }

        override fun onTouchCancelled() {
            calls.add("cancelled")
        }
    }
    private val input = CoreTouchInput(queue, probe) {
        receiversAsked++
        receiver
    }

    private fun runPosted() {
        posted.forEach { it() }
        posted.clear()
    }

    @Test
    fun aFrameIsTimedAndHandledOnTheQueue() {
        input.onFrame(TouchFrame(7, emptyList()))
        assertEquals(emptyList(), calls)
        assertEquals(0, receiversAsked) // the receiver belongs to the queue's thread
        runPosted()
        assertEquals(listOf("touched 7", "touch 7"), calls)
    }

    @Test
    fun aCancelGoesTheSameWay() {
        input.onCancel()
        assertEquals(emptyList(), calls)
        runPosted()
        assertEquals(listOf("cancelled"), calls)
    }
}
