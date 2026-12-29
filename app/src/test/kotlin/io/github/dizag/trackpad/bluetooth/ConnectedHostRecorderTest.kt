package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ConnectedHostRecorderTest {
    private val mac = HostId("AA")
    private val pc = HostId("BB")
    private val memory = FakeHostMemory()
    private val recorder = ConnectedHostRecorder(memory)

    @Test
    fun `a connected computer is stored and the latest one wins`() {
        recorder.onState(LinkState.Connected(mac, "Mac"))
        assertEquals(mac, memory.host)

        recorder.onState(LinkState.Waiting)
        recorder.onState(LinkState.Connected(pc, "PC"))
        assertEquals(pc, memory.host)
    }

    @Test
    fun `connecting and failing store nothing`() {
        recorder.onState(LinkState.Connecting(mac))
        recorder.onState(LinkState.Waiting)
        recorder.onState(LinkState.BluetoothOff)

        assertNull(memory.host)
    }
}
