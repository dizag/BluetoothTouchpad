package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FreshLinkRadioTest {
    private val mac = HostId("AA")
    private val pc = HostId("BB")
    private val inner = FakeRadio()
    private val links = FakeRadioLinks()
    private val scheduler = ManualScheduler()
    private val events = RecordingHidEvents()
    private val radio = FreshLinkRadio(inner, links, scheduler) {}
    private val profile = radio.open(events)!!

    private val calls get() = inner.profile.calls

    private fun registered(yes: Boolean = true) = inner.profile.events.onRegistration(yes)

    private fun hid(phase: ConnectionPhase, host: HostId = mac) = inner.profile.events.onConnection(host, "Mac", phase)

    /** The computer opened the link before the app was there. */
    private fun connectOverAnInheritedLink() {
        registered()
        profile.connect(mac)
        hid(ConnectionPhase.CONNECTING)
        hid(ConnectionPhase.CONNECTED)
    }

    @Test
    fun `a link made while registered is used as it is`() {
        registered()
        profile.connect(mac)
        links.change(mac, up = true)
        hid(ConnectionPhase.CONNECTED)

        assertEquals(listOf("connect AA"), calls)
        assertEquals(listOf("registered true", "AA CONNECTED"), events.heard)
    }

    @Test
    fun `an inherited link is dropped and made anew before anyone hears of a connection`() {
        connectOverAnInheritedLink()
        assertEquals(listOf("connect AA", "disconnect AA"), calls)

        hid(ConnectionPhase.DISCONNECTED)
        assertEquals(listOf("connect AA", "disconnect AA"), calls)

        links.change(mac, up = false)
        assertEquals(listOf("connect AA", "disconnect AA", "connect AA"), calls)
        assertFalse(events.heard.any { "CONNECTED" in it })

        links.change(mac, up = true)
        hid(ConnectionPhase.CONNECTED)
        assertEquals("AA CONNECTED", events.heard.last())
        assertEquals(3, calls.size)
    }

    @Test
    fun `the link may be reported down before the profile`() {
        connectOverAnInheritedLink()
        links.change(mac, up = false)
        hid(ConnectionPhase.DISCONNECTED)

        assertEquals(listOf("connect AA", "disconnect AA", "connect AA"), calls)
    }

    @Test
    fun `a link something else keeps up is taken after two seconds, once`() {
        connectOverAnInheritedLink()
        hid(ConnectionPhase.DISCONNECTED)
        scheduler.advance(1_999)
        assertEquals(2, calls.size)
        scheduler.advance(1)
        assertEquals("connect AA", calls.last())

        hid(ConnectionPhase.CONNECTED)
        assertEquals("AA CONNECTED", events.heard.last())
        assertEquals(3, calls.size)
    }

    @Test
    fun `the computer calling back by itself is let in`() {
        connectOverAnInheritedLink()
        hid(ConnectionPhase.DISCONNECTED)
        hid(ConnectionPhase.CONNECTED)
        scheduler.advance(10_000)

        assertEquals("AA CONNECTED", events.heard.last())
        assertEquals(listOf("connect AA", "disconnect AA"), calls)
    }

    @Test
    fun `the computer starting to call back is not called over`() {
        connectOverAnInheritedLink()
        hid(ConnectionPhase.DISCONNECTED)
        hid(ConnectionPhase.CONNECTING)
        links.change(mac, up = false)
        scheduler.advance(10_000)

        assertEquals("AA CONNECTING", events.heard.last())
        assertEquals(listOf("connect AA", "disconnect AA"), calls)
    }

    @Test
    fun `asking for the same computer during the wait changes nothing`() {
        connectOverAnInheritedLink()
        hid(ConnectionPhase.DISCONNECTED)

        assertTrue(profile.connect(mac))
        assertEquals(listOf("connect AA", "disconnect AA"), calls)
        links.change(mac, up = false)
        assertEquals("connect AA", calls.last())
    }

    @Test
    fun `another computer asked for during the wait ends it`() {
        connectOverAnInheritedLink()
        hid(ConnectionPhase.DISCONNECTED)
        profile.connect(pc)
        scheduler.advance(10_000)

        assertEquals(listOf("connect AA", "disconnect AA", "connect BB"), calls)
    }

    @Test
    fun `a refused disconnect keeps the inherited link`() {
        inner.profile.disconnects = false
        connectOverAnInheritedLink()

        assertEquals("AA CONNECTED", events.heard.last())
    }

    @Test
    fun `a refused second connect is a lost computer`() {
        connectOverAnInheritedLink()
        inner.profile.connects = false
        hid(ConnectionPhase.DISCONNECTED)
        links.change(mac, up = false)

        assertEquals("AA DISCONNECTED", events.heard.last())
    }

    @Test
    fun `giving up during the wait connects nobody`() {
        connectOverAnInheritedLink()
        hid(ConnectionPhase.DISCONNECTED)

        assertFalse(profile.disconnect(mac))
        links.change(mac, up = false)
        scheduler.advance(10_000)

        assertEquals(listOf("connect AA", "disconnect AA"), calls)
    }

    @Test
    fun `giving up before the profile is down hears that it went`() {
        connectOverAnInheritedLink()

        assertTrue(profile.disconnect(mac))
        hid(ConnectionPhase.DISCONNECTED)
        scheduler.advance(10_000)

        assertEquals("AA DISCONNECTED", events.heard.last())
        assertFalse("connect AA" in calls.drop(1))
    }

    @Test
    fun `another computer is not mixed up with the one being dropped`() {
        connectOverAnInheritedLink()
        hid(ConnectionPhase.DISCONNECTED)
        links.change(pc, up = false)

        assertEquals(listOf("connect AA", "disconnect AA"), calls)
    }

    @Test
    fun `a new registration trusts no link from before it`() {
        registered()
        links.change(mac, up = true)
        registered(false)
        assertNull(links.onChange)

        registered()
        hid(ConnectionPhase.CONNECTED)

        assertEquals(listOf("disconnect AA"), calls)
    }

    @Test
    fun `the user sees one connect, not the change of the link`() {
        val listener = RecordingListener()
        val link = LinkController(radio, scheduler, listener, HostReports(listener), FakePicker(), {}, {})
        link.start(mac)
        inner.profile.events.onReady()
        registered()
        hid(ConnectionPhase.CONNECTED)
        hid(ConnectionPhase.DISCONNECTED)
        links.change(mac, up = false)
        assertEquals(listOf(LinkState.Waiting, LinkState.Connecting(mac)), listener.states)

        links.change(mac, up = true)
        hid(ConnectionPhase.CONNECTED)
        assertEquals(LinkState.Connected(mac, "Mac"), listener.states.last())
        assertEquals(3, listener.states.size)
    }

    @Test
    fun `a computer calling in without a word before counts as connecting while its link is made anew`() {
        val listener = RecordingListener()
        val link = LinkController(radio, scheduler, listener, HostReports(listener), FakePicker(), {}, {})
        link.start(mac)
        inner.profile.events.onReady()
        registered()
        hid(ConnectionPhase.DISCONNECTED)
        hid(ConnectionPhase.CONNECTED, pc)
        assertEquals(LinkState.Connecting(pc), listener.states.last())

        scheduler.advance(1_500)
        hid(ConnectionPhase.DISCONNECTED, pc)
        links.change(pc, up = false)
        assertEquals(listOf("register", "connect AA", "disconnect BB", "connect BB"), calls)
    }

    @Test
    fun `a renewal the system never answers is given up and tried again`() {
        val listener = RecordingListener()
        val link = LinkController(radio, scheduler, listener, HostReports(listener), FakePicker(), {}, {})
        link.start(mac)
        inner.profile.events.onReady()
        registered()
        hid(ConnectionPhase.CONNECTED)
        scheduler.advance(17_000)
        assertEquals("connect AA", calls.last())

        hid(ConnectionPhase.CONNECTED)
        assertEquals(LinkState.Connected(mac, "Mac"), listener.states.last())
        assertEquals(1, calls.count { it == "disconnect AA" })
    }

    @Test
    fun `another computer connecting ends the wait`() {
        connectOverAnInheritedLink()
        hid(ConnectionPhase.DISCONNECTED)
        links.change(pc, up = true)
        hid(ConnectionPhase.CONNECTED, pc)
        links.change(mac, up = false)
        scheduler.advance(10_000)

        assertEquals("BB CONNECTED", events.heard.last())
        assertEquals(listOf("connect AA", "disconnect AA"), calls)
    }

    @Test
    fun `another inherited link is not disturbed by the wait for the first`() {
        connectOverAnInheritedLink()
        hid(ConnectionPhase.DISCONNECTED)
        hid(ConnectionPhase.CONNECTED, pc)
        scheduler.advance(10_000)
        hid(ConnectionPhase.DISCONNECTED, pc)
        links.change(pc, up = false)

        assertEquals(listOf("connect AA", "disconnect AA", "disconnect BB", "connect BB"), calls)
    }

    @Test
    fun `coming back to a link already tried does not drop it again`() {
        connectOverAnInheritedLink()
        hid(ConnectionPhase.DISCONNECTED)
        profile.connect(pc)
        profile.connect(mac)
        hid(ConnectionPhase.CONNECTED)

        assertEquals("AA CONNECTED", events.heard.last())
        assertEquals(1, calls.count { it == "disconnect AA" })
    }

    @Test
    fun `a link whose disconnect was refused is left alone afterwards`() {
        inner.profile.disconnects = false
        connectOverAnInheritedLink()
        inner.profile.disconnects = true
        hid(ConnectionPhase.CONNECTED)

        assertEquals(1, calls.count { it == "disconnect AA" })
    }

    @Test
    fun `a registration answered after closing starts no watch`() {
        profile.close()
        registered()

        assertNull(links.onChange)
    }

    @Test
    fun `a computer that connects while being left for another is still left`() {
        val listener = RecordingListener()
        val link = LinkController(radio, scheduler, listener, HostReports(listener), FakePicker(), {}, {})
        link.start(mac)
        inner.profile.events.onReady()
        registered()
        link.connect(pc)
        hid(ConnectionPhase.CONNECTED)
        hid(ConnectionPhase.DISCONNECTED)

        assertEquals(listOf("register", "connect AA", "disconnect AA", "connect BB"), calls)
    }

    @Test
    fun `a computer left once is renewed when it is asked for again`() {
        registered()
        profile.connect(mac)
        profile.disconnect(mac)
        hid(ConnectionPhase.DISCONNECTED)
        profile.connect(mac)
        hid(ConnectionPhase.CONNECTED)

        assertEquals(listOf("connect AA", "disconnect AA", "connect AA", "disconnect AA"), calls)
    }

    @Test
    fun `closing ends the watch and the wait`() {
        connectOverAnInheritedLink()
        hid(ConnectionPhase.DISCONNECTED)
        profile.close()
        scheduler.advance(10_000)

        assertNull(links.onChange)
        assertEquals("close", calls.last())
    }
}

private class FakeRadioLinks : RadioLinks {
    var onChange: ((HostId, Boolean) -> Unit)? = null

    override fun watch(onChange: (host: HostId, up: Boolean) -> Unit): Cancellable {
        this.onChange = onChange
        return object : Cancellable {
            override fun cancel() {
                this@FakeRadioLinks.onChange = null
            }
        }
    }

    fun change(host: HostId, up: Boolean) {
        onChange?.invoke(host, up)
    }
}

private class RecordingHidEvents : HidEvents {
    val heard = mutableListOf<String>()

    override fun onReady() = Unit

    override fun onLost() = Unit

    override fun onRegistration(registered: Boolean) {
        heard += "registered $registered"
    }

    override fun onConnection(host: HostId, name: String, phase: ConnectionPhase) {
        heard += "${host.address} $phase"
    }
}
